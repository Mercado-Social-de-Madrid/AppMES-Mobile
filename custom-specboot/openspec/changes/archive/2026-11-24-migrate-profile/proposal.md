# Proposal

## Why

The drawer's account header and the member card's photo open a "coming soon" placeholder, and logout is a
temporary drawer link. U9 (profile), next in the inventory's order, brings the legacy "Cuenta" screen.

## What Changes

- **Profile screen** (legacy `ProfileActivity`, `activity_profile.xml`, toolbar "Cuenta"): the round profile
  image (or the default avatar), "Cambiar imagen", the name, "Tipo" (Consumidora, Entidad, or the guest
  account's notice with its expiry date) and "Mercado" (the node's name). Built from the stored account, with
  no request (the legacy refresh on open was commented out).
- **Change the profile image** (legacy EasyImage + Dexter + `ProfilePresenter.onImagePicked`): asks for the
  camera permission, then offers camera or gallery; without the permission, the gallery opens directly. The
  image is rotated by its EXIF data, scaled to 800 px wide and sent as a base64 JPEG to `PUT profile_image/`
  ("Subiendo imagen..."). The returned image replaces the stored one everywhere (profile, drawer, card). A
  failure shows "Ha habido un error al subir la imagen".
- **Logout** ("Cerrar sesión", purple outline): ends the session as the drawer link did and returns to where
  the profile was opened from.
- **Delete account** ("Eliminar cuenta", dark red): the legacy dialog, then an e-mail to the node's contact
  address with the subject "Solicitar baja y eliminar cuenta" and the member number in the body.
- **Removes** the drawer's temporary "Cerrar sesión" link and the profile placeholder.
- **Corrects the inventory**: no name, surname or NIF editing (user decision, 2026-11-24). The legacy
  `onSaveProfile` (`PUT consumer/`) was never called. `PUT consumer/` and its TODO (7.8) move to U10.
- **Deliberate differences**: the photo is 800 px wide (user decision, 2026-11-24; legacy 400 px), scaled
  *after* rotating it, where the legacy order left portrait camera photos narrower. Smaller images are not enlarged. A picker error shows the legacy
  error text instead of the raw exception message. Without a member number, the deletion e-mail has an empty
  body instead of "Número de socia: null".

## Capabilities

### New Capabilities

- `profile`: the profile screen and its contents, changing the profile image (permission, sources,
  processing, upload, result), logout from the profile and the account deletion request.

### Modified Capabilities

- `app-shell`: the account header no longer offers "Logout", and tapping it opens the profile instead of a
  placeholder.
- `session`: "Logout" moves from the drawer to the profile.
- `member-card`: the "logout while on the card" scenario now logs out from the profile opened from the card.

## Non-goals

- Editing the name, surname, NIF or any other account field. `PUT consumer/` and `PUT provider/` are not
  ported here.
- Cropping the photo, removing it, or deleting the account in the app (the legacy app sends an e-mail).
- Refreshing the profile when the screen opens (the legacy refresh was commented out).
- iOS checks that need a Mac: the camera and photo pickers, the permission prompt and the upload run on
  iOS (compiled on Linux only).

## Impact

- **`:shared`**: a new `features/profile` (RemoteDS for `profile_image/`, repository, image processing,
  ViewModel, screen); `features/auth` (the stored image replaced after an upload); `features/home` (the
  drawer link removed); `features/auth/ui/navigation.kt` (the placeholder entry removed); `composeResources`
  (legacy strings in es and eu).
- **`:androidApp`** / **`iosApp`**: none expected (`CAMERA` and `NSCameraUsageDescription` exist since U12).
- **Dependencies**: FileKit (`dialogs`, `dialogs-compose`, `core`) and moko-permissions (+ `compose`,
  camera), both in the approved catalog (doc 01).
- **API**: `PUT profile_image/`; untestable until new test credentials exist.
- **Docs**: inventory (U9 row corrected, §3, §4, §6), plan, data model, doc 05 (permissions, image
  processing), doc 09 (profile screen), doc 01 (libraries in use).
