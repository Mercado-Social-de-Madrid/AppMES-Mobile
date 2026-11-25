# Proposal

## Why

The legacy app shows a banner at the top of the home screen when Google Play has a newer version (library
`SimpleAppUpdate`). The KMP app has no notice, so users on an old build never hear about fixes; iOS needs one
too. U18 is next in the inventory's order (§4), and §7.6 already approved porting Festiverso's checker with fixes.

## What Changes

- **Update banner on the home screen**, where the legacy one was: below the toolbar, above the tab, covered by
  the drawer. Legacy look (green_light, purple SinkinSans text): "¡Nueva versión disponible!", "ACTUALIZAR" and
  a close button. The Basque texts are new (the legacy library had none, so Basque users saw English).
- **One check per app start.**
- **Closing the banner remembers that version** (§7.6.7): it comes back only for a newer store version. The
  legacy banner came back on every start.
- **Android (Play in-app updates):**
  - Shown when Play reports an update; never in debug builds or installs not from Play.
  - "Actualizar" starts the **flexible** flow (consent, background download). When the download finishes, the
    banner reads "Actualización descargada" with "REINICIAR", which installs and restarts. A download finished
    in an earlier session shows that banner on start.
  - The **immediate** flow instead when the Play release sets a high update priority.
  - The store page when Play allows neither flow, and an interrupted immediate update resumes on return (both
    as in the legacy app).
- **iOS (App Store lookup):** Apple's public lookup for the app's bundle id and the device's store country; the
  versions compared part by part (Festiverso compared `2.0` as older than `1.9.9`); skipped when the store
  version needs a newer iOS; "Actualizar" opens the store page from the answer. Not checkable without a Mac and
  a published iOS app.
- **Accessibility:** the banner is announced politely when it appears; the close button has a label.
- **Dropped:** the legacy 6-hourly background check, its notification and its notification-permission request.
  The app has no WorkManager, so the legacy scheduled work never runs again.

## Capabilities

### New Capabilities

- `app-update`: the update notice: when the banner shows, its look and texts, dismissal per version, the Android
  Play flows and the iOS App Store lookup.

### Modified Capabilities

None. The banner's place on the home screen is specified in `app-update`.

## Non-goals

- A periodic background check or a notification.
- A forced update or a minimum version: high priority still waits for a tap.
- A download progress bar (Play shows its own notification).
- The banner on screens other than home.
- Checking the Play flows against a real Play release: that needs the internal testing track (plan, Phase 2);
  meanwhile they are tested with Play's `FakeAppUpdateManager`.
- Push (U17), dark mode, tablet or landscape layouts.

## Impact

- **`:shared`**:
  - New `features/appupdate/{data,domain,ui}`: the `AppUpdateChecker` platform-service interface; the iOS
    lookup DTO, RemoteDS and version comparison (in `commonMain`, tested on the JVM); the dismissed-version
    LocalDS (Settings); a repository that checks once per process; `AppUpdateViewModel` and the banner.
  - `androidMain`: `AndroidAppUpdateChecker` (Play `app-update-ktx`) and a current-activity holder.
  - `iosMain`: `IosAppUpdateChecker` with its own plain Ktor client.
  - `di.kt` and both `platformModule`s; `HomeScreen` hosts the banner; five strings in `composeResources` (es + eu).
- **`:androidApp`**: `MesApp` registers the activity holder.
- **Dependencies**: Play `app-update-ktx`, approved in doc 01's catalog but not yet in `libs.versions.toml`;
  `androidMain` only.
- **No** Room, MES API or migrated-preference change; the library's own preference (last notified version) is
  dropped.
