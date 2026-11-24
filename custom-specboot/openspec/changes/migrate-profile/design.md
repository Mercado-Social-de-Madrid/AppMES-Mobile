# Design

## Context

See `proposal.md` for the scope and the user decisions of 2026-11-24 (image only, keep "Eliminar cuenta",
camera + gallery). Current state:

- **Session** (`features/auth`, U7): `AuthRepository` exposes `account: Flow<Account?>` from `SessionCacheDS`
  (Settings, `StoredAccount`), gated by the token in `SessionHolder` (`SecureStorage`). `StoredAccount.profileImage`
  holds the path the API sends; `toDomainAccount` prefixes the media URL. `refreshAccount()` already guards a
  late answer: it stores only if the session still exists.
- **Navigation**: `Routes.Profile` exists. The drawer header (`AppDrawer`) and the member card photo
  (`MemberCardScreen`) both push it from `homeEntries`. `authEntries` maps it to `ComingSoonScreen`. The drawer
  has the temporary `btn_logout` link calling `HomeViewModel.onLogout()`.
- **Platform**: the manifest declares `CAMERA` (U12, `required=false`); `Info.plist` has
  `NSCameraUsageDescription`. EasyQRScan asks for its own permission. Nothing else asks for permissions yet.
  minSdk is 24.
- **Legacy** (read-only): `ProfileActivity` / `ProfilePresenter` / `UserInteractor.updateProfileImage`,
  `activity_profile.xml`. The presenter's `refreshProfile` is commented out, and `onSaveProfile` is never
  called. The legacy code resizes *before* it rotates, decodes the full photo (an OOM risk), compresses at JPEG
  quality 100 and encodes with `Base64.DEFAULT`, which gives 76-character lines ending in `\n`.
- **No test credentials** since 2026-11-23: `PUT profile_image/` cannot be called with a real session.

## Goals / Non-Goals

**Goals:** port the screen and its look (doc 09); put the image work (rotation, scaling, JPEG) behind a
platform interface whose size rule is pinned by host tests; keep the session's "late answer" guard for the
upload; keep the permission logic testable in the ViewModel.

**Non-Goals:** a generic permissions service for the whole app (U17 decides for notifications); a shared image
picker component beyond what this screen needs.

## Decisions

### D1. Feature layout and data flow

```mermaid
flowchart LR
  UI[ProfileScreen] --> VM[ProfileViewModel]
  VM -->|account Flow| AR[AuthRepository]
  VM --> UC[ChangeProfileImageUseCase]
  UC --> IP[ImageProcessor<br/>platformModule]
  UC --> PR[ProfileRepository]
  PR --> RDS[ProfileRemoteDS<br/>PUT profile_image/]
  UC -->|setProfileImage if same token| AR
  AR --> SC[(SessionCacheDS<br/>Settings)]
```

- `features/profile/data`: `ProfileRemoteDS.updateProfileImage(base64)` (`safeRequest`, JSON
  `{"profile_image": …}`, `ProfileImageBody` for both the request and the answer), and
  `ProfileRepository.uploadProfileImage(jpeg: ByteArray): ApiResult<String>` (encodes, sends, returns the path
  or `UnexpectedError` when the answer has none).
- `features/profile/domain`: `ImageProcessor` (interface), `profileImageSize(w, h, rotation)` (pure rule),
  `ChangeProfileImageUseCase`, `legacyBase64(bytes)`.
- `features/auth`: `AuthRepository.setProfileImage(path, whileToken)` stores the path only if the token is still
  the one the upload started with. Comparing the token catches a logout, a node change and an expiry, and also
  a new login during the upload.
- A use case, not a repository-to-repository dependency: doc 03 combines repositories in use cases.
- **Alternative considered**: putting `profile_image/` in `AuthRemoteDS` / `AuthRepository`, next to the
  profile reads. Rejected: `AuthRepository` would grow image work, and U10's `PUT consumer/` would follow it
  there. `features/profile/data` is the home for account writes.

### D2. Image processing behind `ImageProcessor` (platform)

`suspend fun toUprightJpeg(bytes: ByteArray, maxWidth: Int = 800): ByteArray?` (null when the bytes cannot be
decoded). It is bound in both `platformModule`s and runs off the main thread.

- **Size rule, common and host-tested**: `profileImageSize(width, height, rotationDegrees)` swaps the sides for
  90° and 270°, then scales to `min(800, uprightWidth)` keeping the ratio (rounded). Both platforms call it, so
  the rule the spec pins is tested once.
- **Android**: `android.media.ExifInterface(InputStream)` (API 24, framework; no new library) reads the
  orientation. `BitmapFactory` first decodes the bounds, then decodes with an `inSampleSize` that keeps the
  bitmap at least as wide as the target (no full-size 12 MP decode, unlike the legacy app). Then it scales, rotates
  with a `Matrix` and compresses to JPEG at quality 100 (legacy). Flips and transposes (EXIF 2, 4, 5, 7) are
  applied too; the legacy app ignored them.
- **iOS**: `UIImage(data:)` carries the orientation. Drawing it with `UIGraphicsImageRenderer` at the target size
  makes it upright. Then `UIImageJPEGRepresentation(…, 1.0)`.
- **Alternative considered**: FileKit's `compressImage`. Rejected: it fits the image inside max bounds,
  its EXIF handling differs between platforms and is not documented, and the 800 px rule could not be pinned.

### D3. Base64 exactly as the legacy app sent it

`legacyBase64(bytes)` gives standard Base64 in 76-character lines joined by `\n`, with a trailing `\n`
(Android `Base64.DEFAULT`). The server's decoder cannot be tried without credentials, so the app sends the
format that is known to work. This is pinned by a host test. Moving to plain Base64 can wait for a server test
(plan).

### D4. Image sources: FileKit

- `filekit-dialogs-compose`: `rememberCameraPickerLauncher` (Android `TakePicture`; iOS
  `UIImagePickerController`) and `rememberFilePickerLauncher(type = FileKitType.Image)` (Android photo picker;
  iOS `PHPicker`, neither needs a permission). `PlatformFile.readBytes()` (`filekit-core`) feeds the use case.
  The camera writes into a fixed cache file the screen passes (`destinationFile`), deleted once read: FileKit returns
  the photo as a FileProvider URI, which its `delete()` cannot remove (found on the 8.1 emulator).
- The version is taken from the catalog's line (Festiverso uses 0.15.0) and checked against Kotlin and
  Compose 1.12 at apply. If FileKit needs `FileKit.init(activity)` or a `FileProvider`, the init goes in
  `MainActivity` and the provider in the manifest, both allowed in `:androidApp`. If it does not work, stop and
  ask.
- **The chooser**: instead of the legacy system chooser intent, a `MesAlertDialog` titled "Cambiar imagen" with
  two rows, "Hacer una foto" and "Elegir de la galería" (new strings, added to the Basque review list), and
  "CANCELAR" (without a button the dialog kept an empty button row). Recorded
  in doc 09 as a necessary change: there is no common chooser intent across platforms.

### D5. Camera permission: moko-permissions, logic in the ViewModel

- `moko-permissions` + `-compose` + the camera module (check the module split of the chosen version).
  `PermissionsController` is created and bound in the screen (`rememberPermissionsControllerFactory`,
  `BindEffect`). The screen only runs what the ViewModel asks for and reports back.
- `ProfileViewModel.onChangeImageClick(state: CameraPermission)` takes the state read through the
  controller: `Granted`, `NotDetermined`, `Denied` (can ask again) or `DeniedAlways`. It decides:
  - `Granted` → the chooser;
  - `NotDetermined` → `UiAction.RequestCameraPermission`;
  - `Denied` → the rationale dialog ("Adelante" → request; "Cancelar" → `UiAction.OpenGallery`, as the legacy
    `cancelPermissionRequest` → `onPermissionDenied` → gallery);
  - `DeniedAlways` → `UiAction.OpenGallery`.

  `onCameraPermissionResult(granted)` then opens the chooser or the gallery. Every branch has a ViewModel test.
- **Alternative considered**: a platform `CameraPermission` service in `platformModule`. Rejected because
  moko-permissions is the catalog's choice and doc 05 allows "a library that handles it".

### D6. ViewModel state and messages

`UiState(account: ProfileModel?, dialog: None | Chooser | Rationale | DeleteAccount, uploading: Boolean,
messages)`. `ProfileModel` holds the image URL, display name, type text input (person / entity / guest with
date) and node name, mapped from `AuthRepository.account` combined with the selected node. `UiAction`
(compare-and-clear): `RequestCameraPermission`, `OpenCamera`, `OpenGallery`, `OpenDeletionMail(address, memberId)`
(the screen adds the localized subject and body, as the entity detail's `OpenBenefitMail`: a ViewModel cannot read
`composeResources` strings), `Close` (after logout). Results:

- `onImageChosen(bytes)` → `uploading = true` → use case → `Success`: nothing shown, as in the legacy app (the
  Flow updates the image); `NetworkError` → `error_no_connection`; any other failure or undecodable image →
  `error_image` (legacy text), as `UserMessage` of kind error (`MesSnackbarHost`, the Toasty look).
- "Subiendo imagen..." is a modal `MesAlertDialog` with `MesProgress`, not dismissable. Leaving the screen
  mid-upload is not possible, so the request is not cancelled halfway (the legacy `ProgressDialog` could be
  dismissed with back while the upload went on).
- `account == null` (logged out or expired): the screen shows nothing. After a logout the `Close` action pops
  it. After an expiry the existing 401 flow replaces the back stack with the login.

### D7. Logout and navigation

- `features/profile/ui/navigation.kt`: `profileEntries(backStack)` maps `Routes.Profile` to `ProfileScreen(onBack,
  onClose)`, both `removeLastOrNull()`. The placeholder entry leaves `authEntries`. `Navigation.kt` calls
  `profileEntries`.
- "Cerrar sesión" → `ProfileViewModel.onLogout()` → `AuthRepository.logout()` → `UiAction.Close`. The profile
  sits on top of the home entry, so it returns to the tab it was opened from (the card → the card, logged out).
- The drawer's temporary link, `DrawerActions.onLogoutClick`, `HomeViewModel.onLogout()` and their tests are
  removed. `AppDrawerUiTest` asserts that no "Cerrar sesión" is shown.

### D8. Account deletion e-mail

`mailtoUri(address, subject)` (U1) gains an optional `body` (`&body=`, same encoding) and accepts a missing
address (`mailto:?subject=…`); `:` stays readable (RFC 6068). The ViewModel's `OpenDeletionMail` carries the
node's `contactEmail` and the member id (each null when blank); the screen builds the link with `leave_request` and
`member_id_x` (only with a member id) and opens it with `tryOpenUri`. "No mail app" shows `no_app_to_open_link`
(`onLinkNotOpened`, as the drawer and the entity detail do). The legacy chooser
title "Enviar solicitud de baja" is not used: `mailto:` opens the mail app directly, as in U1 and U4.

### D9. Screen layout (doc 09)

From `activity_profile.xml`: `AppScaffold` titled "Cuenta" with a back arrow; scrolling content on
`greenGradientBackground()`; a `GreyInfo` band (15 dp padding) with two centred columns:

- the left column: a 110 dp round image (Coil, `img_drawer_avatar` as placeholder and error) and `MesButton`
  "Cambiar imagen" (min width 0, 8 dp above, 20 dp below);
- the right column (15 dp start margin): the name as `TextTitle` (League Gothic, `headlineSmall`, 20 dp below),
  then "Tipo" / value and "Mercado" / value (`text_small_2`, values purple bold).

Then "Cerrar sesión" (`ButtonMes.Green` with the `bg_button_purple_outline` background, not upper-case) and
"Eliminar cuenta" (`ButtonMes`, `red_dark` tint, not upper-case), each 20 dp above and 15 dp below. Two
`MesButton` variants may be needed (purple outline; red). Their sizes and the contrast of white on `RedDark`
are measured at apply. Any fix goes in doc 09's fixes table.

## Risks / Trade-offs

- **The upload is untested against the server** (no credentials). → The legacy Base64 format (D3) and body;
  `ProfileRepositoryTest` pins the request with `MockEngine`; a real upload is added to the plan's
  credential list.
- **Same image path after an upload** (if the server overwrites one file name): Coil would show the cached
  old image. → Check with credentials. If the path repeats, add a cache-busting key (the upload time) to the
  stored path's request, recorded as a fix.
- **FileKit / moko on Compose 1.12 or Kotlin** may not resolve. → Checked first (tasks 1.x); stop and ask
  before any workaround.
- **Emulator camera**: the virtual scene gives a photo, so the camera path can be tried; its EXIF orientation
  may always be 0. → The device tests feed JPEGs with EXIF 6 and 8 to the Android `ImageProcessor`.
- **iOS** pickers, permission and processing are compiled only. → On the Mac list in the plan.
- **Upload size**: 800 px wide (user decision; the legacy app sent 400 px) at JPEG quality 100 is roughly
  four times the legacy payload (a few hundred KB, a third more as Base64). The server's request size limit is
  unknown. → Check with credentials; if it is rejected, lower the JPEG quality before the width (recorded as a
  fix).
- **Size**: FileKit and moko add little next to U12's ML Kit. The APK difference is recorded.

## Migration Plan

No device data: the profile image path already lives in `session_account` (U7), and no legacy key belongs to
U9 (inventory §5.1). Shipped with the parity release; there is no rollback beyond the usual release.
