# Proposal

## Why

Entities use the member check to confirm, at the counter, that a customer is an active member before giving the
network's discount. U11 shows the card's QR code; nothing reads it yet. U12 is next in the inventory's order.

## What Changes

- **Scan a member's QR code** (legacy `MemberCardFragment` scan menu, zxing): logged in as an entity, the "Member
  card" tab's toolbar shows a scan button. It opens a full-screen camera scanner ("Enfoca al código QR de la
  socia"). A member card code is checked; any other code shows "El enlace no es válido" and scanning goes on.
- **Type a member id** (legacy `EditTextDialog`): a second toolbar button asks for the number and checks it
  in the selected node.
- **The check** (legacy `MemberCheckHelper`, `GET member_status/?city=&member_id=`): "Comprobando socia: X" while
  it runs, then a dialog with a green check or a red cross: "Socia ACTIVA" or "Socia INACTIVA", "Número de socia: X"
  and "Atrás". An unknown member shows "No se ha encontrado el número de socia". Other failures show the usual
  error message.
- **Member card links open the app** (Android App Links, legacy `MainPresenter.checkIntentUriReceived`): scanning a
  card with the phone's camera opens the app and checks the member. When the user is not logged in as an entity,
  a dialog explains that only registered entities can check a member.
- **Camera permission** asked when the scanner opens; refused, the scanner shows the legacy text and a settings
  button.
- **Instance configuration in one file** (user decision): `BASE_URL` and `PUBLIC_URL` move from `InstanceConfig.kt`
  to a git-ignored `instance.properties` (committed template, empty values). Gradle generates `InstanceConfig` from
  it and puts the public site's host in the Android manifest, so a fork configures its site once.
- **Deliberate differences**:
  - **`/qr` links are no longer caught** (user decision). They were the 2023-removed payment codes, and the
    site answers 404 for them, so they open in the browser.
  - **An empty member id is not sent.** The server fails with 500 on it.
  - **The scanner keeps scanning after an unreadable code** instead of closing.
  - The camera permission flow is the library's: no separate rationale dialog.

## Capabilities

### New Capabilities

- `member-check`: scanning a member's QR code, typing a member id, the status check and its results, the member
  card App Links, who may check, and the camera permission.

### Modified Capabilities

None: the card tab's new toolbar buttons belong to `member-check`.

## Non-goals

- **iOS universal links** (user decision): the production site has no `apple-app-site-association` file, and the
  entitlement needs the Apple team and a Mac. iOS gets the scanner and the typed check. The shared link parsing
  makes the links work once the server file and the entitlement exist.
- Codes of another instance's site ("not valid"); the member's type, intercoop or guest flags from
  `member_status/` (ignored by the legacy app too); a scan history or offline checks.

## Impact

- **`:shared`**: a new `features/membercheck` (RemoteDS, repository, link parsing, ViewModels, scanner and dialog
  screens); `features/home` (the toolbar buttons on the card tab); `shared/navigation` (routes, dialog scenes,
  `parseDeepLink`); a `QrScanner` composable over EasyQRScan; `composeResources` (legacy strings and icons).
- **`:androidApp`**: the `CAMERA` permission and the `/socia` App Link intent filter, its host from the instance
  config.
- **`iosApp`**: `NSCameraUsageDescription`.
- **Build**: `instance.properties` and its template, a Gradle step generating `InstanceConfig`, the manifest
  placeholder. Every checkout moves its two values once.
- **Dependencies**: EasyQRScan (approved, 7.5).
- **Server**: none; a fork's site must serve `/.well-known/assetlinks.json` for its app (production does).
- **Docs**: inventory U12, plan, data model, doc 01, doc 05, doc 09, README.
