# Design

## Context

See `proposal.md` for the motivation and `specs/member-check/spec.md` for the behaviour. The state this change
builds on:

- **Legacy** (`MemberCardFragment` menu, `MemberCheckHelper`, `UserInteractor.getMemberStatus`,
  `MainPresenter.checkIntentUriReceived`, `EditTextDialog`, manifest):
  - the menu (`member_card.xml`) shows `ic_scan_qr` ("Buscar") and `ic_check` ("Comprobar") for entities only;
  - zxing `IntentIntegrator` opens its capture screen with "Enfoca al código QR de la socia". A scanned code
    starting with `URL_QR_MEMBER_CARD` is parsed with `Uri.getQueryParameter("city" / "member_id")`; anything
    else toasts `invalid_link`;
  - the typed id is checked with the **current node's** shortname; a scanned code with **its own** `city`;
  - `GET member_status/?city=&member_id=` shows a `ProgressDialog` ("Comprobando socia: %s"), then an `AlertDialog`:
    icon `ic_green_check` / `ic_red_cross`, title `member_status_x` ("Socia %s" with `ACTIVA` / `INACTIVA`), message
    `member_id_x`, button `back` ("Atrás"). A 404 toasts `member_id_not_found`; other errors toast their message;
    offline toasts `no_connection`;
  - App Links: `https://<host>/socia` (autoVerify) and `https://<host>/qr` (not verified). `/socia` with no entity
    logged in shows `not_logged_member_check_message` / "Entendido"; any other link shows `web_link_dialog_message`.
- **Live API** (probed 2026-11-24 without a token, with a made-up member id): `member_status/` is public;
  an unknown member or an unknown city answers `404` with an HTML body; a missing `member_id` answers `500`. A real
  member's answer was not fetched (personal data). Its shape comes from the legacy `MemberStatus`: `city`,
  `is_active`, `is_guest_account`, `is_intercoop`, `member_type`.
- **KMP**:
  - `DeepLinkHolder` exists, fed by `MainActivity` (`onCreate` / `onNewIntent`) and iOS `handleDeepLink`.
    `NavigationViewModel` turns a URL into `UiAction.OpenDeepLink(routes)`, and `Navigation` calls
    `backStack.replaceAll(routes)`; `parseDeepLink(url)` returns null for everything.
  - `HomeTabSpec(title, actions, onBack, overlay)` gives a tab its toolbar actions.
  - `ApiEndpoint(baseUrl, publicUrl)` with `memberCardUrl` and the startup guard (U11). The values come from the
    git-ignored `InstanceConfig.kt` (template `InstanceConfigTemplate.kt.txt`).
  - `NavDisplay` uses no scene strategy yet; `navigation3-ui` 1.2.0 ships `DialogSceneStrategy`.
  - The legacy `ic_green_check` / `ic_red_cross` are already `ic_benefit_yes` / `ic_benefit_no` (doc 09).
- **EasyQRScan 0.7.2**: `ScannerWithPermissions(onScanned: (String) -> Boolean, types, cameraPosition, enableTorch,
  permissionDeniedContent)`; Android on CameraX + the bundled ML Kit model (`com.google.mlkit:barcode-scanning`, no
  Play Services); iOS on AVFoundation; built on Compose 1.10.1 and Kotlin 2.3.10 (the project: 1.12.1, 2.4.20). Its
  manifests declare no permission.

## Goals / Non-Goals

**Goals:**

- One parser for member links, shared by the scanner and the App Links, matching the instance's public site only.
- The check in one place, whatever starts it (scan, typed id, link): one dialog route over the current screen.
- A fork configures its site once; the code, the manifest and the QR code cannot disagree.

**Non-Goals:**

- iOS universal links (user decision): no entitlement, no `apple-app-site-association`.
- Storing results: a check is a one-shot request, never cached (precedent: the U3 search results).

## Decisions

### D1. Feature layout: `features/membercheck`

- `data/MemberCheckRemoteDS`: `getMemberStatus(city, memberId): ApiResult<MemberStatusResponse>` (`safeRequest`).
  `MemberStatusResponse` keeps `is_active` (and decodes the other legacy fields without using them).
- `data/MemberCheckRepository`: `check(city, memberId): ApiResult<MemberStatus>`; no storage. It logs failures with
  Kermit.
- `domain/MemberStatus.kt`: `MemberStatus(memberId, isActive)`.
- `domain/MemberLink.kt`: `MemberLink(city, memberId)` and the pure `parseMemberLink(url, publicUrl): MemberLinkResult`
  (`Valid(link)` / `Invalid` / `NotAMemberLink`), D3.
- `ui/MemberCheckViewModel`, `ui/MemberCheckDialog` (D2, D5), `ui/MemberIdDialog` (D6), `ui/MemberScannerScreen`
  (D4), `ui/navigation.kt` (`memberCheckEntries`).

A feature beside `membercard`: the card shows the code; the check reads it.

### D2. One check dialog route over the current screen

- `Routes.MemberCheck(city: String?, memberId: String?)` is an entry with `DialogSceneStrategy.dialog()` metadata,
  so it draws as a dialog over the entry below. `NavDisplay` gets `sceneStrategy = DialogSceneStrategy()`.
- `MemberCheckViewModel(city, memberId, authRepository, repository)`, imperative (one-shot load in `init`). `city` and
  `memberId` are non-null Strings, blank when the link had none: Koin cannot inject a null parameter (an invalid link
  crashed the app at apply), and the definition is `viewModel { (city: String, memberId: String) -> … }` so the two
  Strings are taken by position, not by type (`MemberCheckKoinTest`). States:
  - `NotAllowed`: the account is not an entity (spec "Only entities check members");
  - `InvalidLink`: `city` or `memberId` missing or blank;
  - `Checking(memberId)`;
  - `Result(memberId, isActive)`;
  - `Failed(UiError)`: 404 → `member_id_not_found`; `NetworkError` → `error_no_connection`; else `toUiError()`.
- Every exit ("Atrás", "Entendido", back, outside tap) pops the route.
- Each starting point pushes the route: the scanner replaces itself with it; the typed-id dialog replaces itself
  with it (`city` = the selected node's shortname); a link adds it through `parseDeepLink`.

*Alternatives:* dialogs inside `HomeScreen` (rejected: a link can arrive over any screen); the result as snackbars,
as the legacy toasts (rejected for errors only: a dialog route cannot show the home's snackbar. Errors are shown in
the same dialog with "Atrás", a minor difference recorded in doc 09).

### D3. Member links: parsing and App Links

- `parseMemberLink(url, publicUrl)` parses with Ktor's `Url`. It is a member link when the scheme is `https`, the
  host equals `publicUrl`'s host, and the path is `/socia` or starts with `/socia/` (the legacy `pathPrefix`). Then
  `city` and `member_id` (trimmed, non-blank) give `Valid`, else `Invalid`. Anything else is `NotAMemberLink`.
- The scanner uses it: `Valid` → check, `Invalid` or `NotAMemberLink` → "El enlace no es válido", keep scanning.
- `parseDeepLink(url, publicUrl, hasNode)`: a member link (valid or not) gives
  `[Routes.Home or Routes.NodeSelection, Routes.MemberCheck(city, memberId)]`. Without a selected node, nobody is
  logged in, so the dialog shows `NotAllowed` over node selection. Other URLs give null, as today.
  `NavigationViewModel` passes `apiEndpoint.publicUrl` and the node state. `Routes.Home` is a `data object`, so the
  replace keeps an existing home and its tab (doc 04).
- Android: one intent filter on `MainActivity` (`VIEW`, `DEFAULT`, `BROWSABLE`, `https`, host `${publicHost}`,
  `pathPrefix` `/socia`, `android:autoVerify="true"`). No `/qr` filter (user decision). `launchMode` stays
  `singleTop`, so `onNewIntent` receives links while the app runs.
- Verification on a debug build: its signature is not in production's `assetlinks.json`, so links are opened with
  `adb shell am start -a android.intent.action.VIEW -d <url> net.mercadosocial.moneda`, which `pm set-app-links`
  can also enable.

### D4. Scanner: `QrScanner` over EasyQRScan

- `shared/ui/QrScanner(onCode: (String) -> Boolean, modifier)` wraps `ScannerWithPermissions(types = QR only,
  cameraPosition = BACK, enableTorch = false)`, with `permissionDeniedContent` showing the legacy
  `need_access_camera_scan_qr` text and a `MesButton` that calls `goToSettings()`. It is the only file importing
  EasyQRScan, so the library can be swapped (inventory 7.5).
- `Routes.MemberScanner` → `MemberScannerScreen`: `MesTopBar` ("Comprobar socia", back), the camera full-screen and
  the prompt "Enfoca al código QR de la socia" over it. `onCode` returns true only for a `Valid` link; otherwise it
  queues "El enlace no es válido" (`MesSnackbarHost`, at most once per distinct code, so a code held in front of the
  camera does not flood) and returns false.
- Permissions: `<uses-permission android:name="android.permission.CAMERA" />` and
  `<uses-feature android:name="android.hardware.camera" android:required="false" />` (the app stays installable
  without a camera); iOS `NSCameraUsageDescription` (Spanish text from `need_access_camera_scan_qr`).
- The bundled ML Kit model is mostly native code (`libbarhopper_v3.so`, 3.1–5.8 MB per ABI) plus about 1 MB of
  models: the universal debug APK went from 23.9 to 47.1 MB (measured at apply), a device's download from a Play
  app bundle grows by about 5–6 MB. Accepted for parity; reported to the user. The alternative (zxing-cpp, inventory
  7.5) would be smaller.

### D5. Dialog and toolbar look

- The check dialog: `MesAlertDialog`. Checking: `MesProgress` and "Comprobando socia: X". Result: the 25 dp icon
  (`ic_benefit_yes` / `ic_benefit_no`, legacy xhdpi 50 px) beside the title "Socia ACTIVA" / "Socia INACTIVA", the message
  "Número de socia: X", the button "ATRÁS" (`dialog_back`).
- Toolbar (`HomeTabSpec.actions` of the card tab, when `HomeViewModel.state.canCheckMembers`): the legacy
  `ic_scan_qr` (PNG, xhdpi, sized in dp) and `ic_check` (vector), white, 48 dp touch targets. **Accessibility fix**:
  their descriptions are "Comprobar socia" (`mes_check_member`) and "Introduce número de socia"
  (`enter_member_id`), not the legacy "Buscar" / "Comprobar", which did not say what they do (recorded in doc 09).
- `HomeViewModel` gains `canCheckMembers = account?.type == Entity`.

### D6. Typed member id dialog

`Routes.MemberIdEntry`: a dialog entry with `MesAlertDialog`, title "Introduce número de socia", a
`BoxedTextField` (text keyboard, as the legacy `TYPE_CLASS_TEXT`: ids need not be digits; `ImeAction.Done`), "COMPROBAR" and "CANCELAR". Its text lives in
`rememberSaveable` (no ViewModel: the form has one field and no request of its own). A blank value marks the
field "Campo obligatorio" and sends nothing. Submits go through `rememberSubmitAction` with a `SubmitFocusSink`
built inside the dialog (frontend standards, "Forms"). A valid id replaces the route with
`Routes.MemberCheck(<selected node shortname>, id)`; the node comes from the home screen's callback.

### D7. Instance configuration in `instance.properties` (user decision)

- `instance.properties` at the repository root, git-ignored: `baseUrl=` and `publicUrl=`. Committed template
  `instance.properties.template` with empty values and comments (the `PUBLIC_URL` KDoc moves there).
- `shared/build.gradle.kts` registers `generateInstanceConfig`. It reads the file through
  `providers.fileContents` (configuration-cache safe) and writes
  `build/generated/instanceConfig/kotlin/net/mercadosocial/moneda/InstanceConfig.kt` with the same
  `object InstanceConfig { const val BASE_URL; const val PUBLIC_URL }`. That directory is added to `commonMain`'s
  `kotlin.srcDir(task)`, so Android and iOS compile it. The values are escaped as Kotlin string literals.
- Missing file or key, or a value failing the U11 rule (`baseUrl` http(s), `publicUrl` https, both ending with
  "/"), or a `publicUrl` with a path: the build fails with a message naming the key and the template, never the
  value. `publicUrl` must be a site root because member links are `<publicUrl>socia/…` and the App Link filter and
  the parser expect `/socia` (found by the adversarial review: a path made the instance's own codes unreadable). The runtime guard in
  `ApiEndpoint` stays.
- `androidApp/build.gradle.kts` reads the same file and sets `manifestPlaceholders["publicHost"]` to `publicUrl`'s
  host.
- `InstanceConfigTemplate.kt.txt` is deleted. `.gitignore` swaps the `InstanceConfig.kt` line for
  `instance.properties`. That file holds the user's uncommitted harness edits, so only this line is staged
  (`git add -p`). Each checkout moves its two values once and deletes its old `InstanceConfig.kt`; otherwise the
  object is declared twice and the build says so.

*Alternative:* keeping `InstanceConfig.kt` plus a host property (rejected by the user: two places to keep in step).

## Risks / Trade-offs

- [EasyQRScan was built on Compose 1.10.1] → Build and run it on both emulators before the screen work (task
  1.3). If it breaks, stop and ask: the fallback is the own CameraX + zxing-cpp implementation behind the same
  `QrScanner` (inventory 7.5).
- [No real camera scan on the emulators] → The emulator's virtual scene can show a poster image. Use a QRose-made
  code image there; if that fails, the scan is verified with a test entity on a real device later. The parser and
  the check are covered by host tests whatever happens.
- [No real `member_status/` answer can be captured] → Synthetic fixtures from the legacy model, labelled; the 404
  and 500 shapes come from the probe.
- [App Links do not verify on debug builds] → `am start` with the URL (D3); production verification needs the
  release key, the same as the legacy app's.
- [Every checkout's build breaks once (D7)] → The error names the template; README and the plan say what to do.

## Migration Plan

No data migration. Build migration: each developer creates `instance.properties` from the template with their two
values and deletes `InstanceConfig.kt`. Users: nothing; App Links keep the legacy host (`mercadosocial.app`) for
the production build.

## Open Questions

- The exact iOS camera-permission text (Info.plist is not localized yet) can be settled during the Mac check.
