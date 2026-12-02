# Releasing the app (manual)

Releases are built and signed by hand: there is no signing config in Gradle and no CI (decided
2026-12-01). Keystores, passwords and store credentials never enter the repository.

## Versioning

- One pair for both platforms: Android `versionCode` / `versionName` in `androidApp/build.gradle.kts`,
  iOS `CURRENT_PROJECT_VERSION` / `MARKETING_VERSION` in `iosApp/Configuration/Config.xcconfig`.
- The versionName major and the versionCode's first digit match; nothing else is tied
  (`3.0` ↔ `3000`, `3.2.1` ↔ any higher `3xxx`, `4.0` ↔ `4000`).
- versionCode only goes up, every upload. The KMP app starts at `3000` / `3.0`, above the legacy
  app's last published `1002`, so it installs as an update of `net.mercadosocial.moneda`.

## Before any release build

1. Bump the version pair (above).
2. `./gradlew :shared:testAndroidHostTest` and, on a Mac, `./gradlew :shared:iosSimulatorArm64Test`.
3. Check the git-ignored config files are the production ones: `instance.properties`,
   `google-services.json`, `GoogleService-Info.plist`.

## Android: Play internal testing

1. Android Studio → *Build › Generate Signed App Bundle or APK* → *Android App Bundle*, module
   `androidApp`, **the legacy app's key** (upload key if Play App Signing is on), variant `release`.
2. Play Console → the `net.mercadosocial.moneda` app → *Testing › Internal testing* → create a
   release and upload the `.aab`. The production track keeps the legacy app until the parity release.
3. Testers: an e-mail list on the internal track; they join through the opt-in link.
4. First upload only: on a device with the last legacy release installed (logged in), join the
   track and update; check that the node, session and language survive (`LegacyDataMigration`).

## iOS: TestFlight

1. In `Config.xcconfig` set your `TEAM_ID` locally (do not commit it).
2. Xcode → scheme `iosApp`, destination *Any iOS Device* → *Product › Archive*.
3. Organizer → *Distribute App* → *App Store Connect* → upload (automatic signing).
4. App Store Connect → TestFlight → add the build to the internal testers group.
