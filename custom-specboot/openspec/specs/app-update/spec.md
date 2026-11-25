# app-update Specification

## Purpose

Tells users on the home screen that their store (Google Play or the App Store) has a newer version of the app,
and lets them update from there, replacing the legacy app's update banner.

## Requirements

### Requirement: Update banner on the home screen

When an update is available, the home screen SHALL show the update banner between the toolbar and the selected
tab, across the full width, with the drawer covering it when open. No other screen SHALL show it. Without an
available update nothing SHALL be shown there and the tab SHALL keep its full height.

#### Scenario: Update available

- **GIVEN** the store has a newer version that the user has not dismissed
- **WHEN** the home screen is shown
- **THEN** the banner is shown below the toolbar and above the tab, with "¡Nueva versión disponible!",
  "ACTUALIZAR" and a close button

#### Scenario: No update

- **GIVEN** the store has no newer version
- **WHEN** the home screen is shown
- **THEN** no banner is shown and the tab starts right below the toolbar

#### Scenario: Drawer over the banner

- **GIVEN** the banner is shown
- **WHEN** the user opens the drawer
- **THEN** the drawer covers the banner, and the toolbar stays visible

#### Scenario: Other screens

- **GIVEN** an update is available
- **WHEN** the onboarding, the node selection or a detail screen is shown
- **THEN** no banner is shown there

### Requirement: Banner look

The banner SHALL keep the legacy look: a green_light background, the message in purple SinkinSans at the legacy
small text size taking the free width, then the "ACTUALIZAR" text button in bold capitals, then a black close
icon. The texts SHALL follow the app language (Spanish and Basque), with Spanish as the fallback.

#### Scenario: Spanish texts

- **WHEN** the banner is shown in Spanish
- **THEN** it reads "¡Nueva versión disponible!" and "ACTUALIZAR"

#### Scenario: Basque texts

- **WHEN** the banner is shown in Basque
- **THEN** its message, button and close label are in Basque, not in English as in the legacy app

#### Scenario: Long texts

- **WHEN** the message does not fit on one line (Basque, large font)
- **THEN** the message wraps and the button and the close icon stay visible at the end

### Requirement: Banner accessibility

Screen readers SHALL announce the banner's message when the banner appears, without interrupting, and SHALL
read the close icon as "Close the new version notice" (in the app language). Both actions SHALL have a touch
target of at least 48 dp.

#### Scenario: Banner appears

- **WHEN** the banner appears with a screen reader on
- **THEN** its message is announced politely

#### Scenario: Close label

- **WHEN** a screen reader focuses the close icon
- **THEN** it reads "Cerrar el aviso de nueva versión" in Spanish

### Requirement: One check per app start

The app SHALL check the store for an update at most once per app start, when the home screen is first shown.
Showing the home screen again in the same run, rotating, or changing the language or the node SHALL NOT check
again. There SHALL be no check in the background.

#### Scenario: Home shown again

- **GIVEN** the check ran when the home screen was first shown
- **WHEN** the user opens a detail and comes back, or changes the app language
- **THEN** the store is not asked again and the banner keeps its state

#### Scenario: Next start

- **WHEN** the app is started again later
- **THEN** the store is checked again

### Requirement: Failed check

A check that fails (no network, no store app, a store error or an unexpected answer) SHALL show no banner and
no error message.

#### Scenario: Offline start

- **GIVEN** the device is offline
- **WHEN** the home screen is first shown
- **THEN** no banner and no error are shown

### Requirement: Dismiss per version

The close button SHALL hide the banner and remember the store version it announced, on this device, across
starts. The banner SHALL NOT show again for that version, and SHALL show again when the store has a newer one.

#### Scenario: Close

- **GIVEN** the banner announces version A
- **WHEN** the user taps the close icon
- **THEN** the banner disappears

#### Scenario: Same version next start

- **GIVEN** the user closed the banner for version A
- **WHEN** the app starts again and the store still has version A
- **THEN** no banner is shown

#### Scenario: Newer version

- **GIVEN** the user closed the banner for version A
- **WHEN** the app starts and the store has version B, newer than A
- **THEN** the banner is shown

### Requirement: Android update availability

On Android, an update SHALL be available when Google Play reports one for the installed app. Debug builds and
installs that did not come from Google Play SHALL never show the banner.

#### Scenario: Play reports an update

- **GIVEN** a release build installed from Google Play
- **WHEN** Play reports a newer version
- **THEN** the banner is shown, unless that version was dismissed

#### Scenario: Not installed from Play

- **GIVEN** a build installed with adb or from another store
- **WHEN** the home screen is first shown
- **THEN** no banner is shown

### Requirement: Android update flow

On Android, "ACTUALIZAR" SHALL start the immediate (full-screen) Play update when the release has a high update
priority (4 or 5) and Play allows it. Otherwise it SHALL start the flexible (background download) update when
Play allows it, else the immediate one. When Play allows neither, it SHALL open the app's Google Play page.

#### Scenario: Normal release

- **GIVEN** the update has priority 0 and Play allows a flexible update
- **WHEN** the user taps "ACTUALIZAR"
- **THEN** Play's flexible update dialog is shown

#### Scenario: High priority release

- **GIVEN** the update has priority 4 or more and Play allows an immediate update
- **WHEN** the user taps "ACTUALIZAR"
- **THEN** Play's full-screen update is shown

#### Scenario: No in-app flow allowed

- **GIVEN** Play allows neither a flexible nor an immediate update
- **WHEN** the user taps "ACTUALIZAR"
- **THEN** the app's page in Google Play opens

#### Scenario: Consent declined

- **WHEN** the user cancels Play's update dialog
- **THEN** the banner stays as it was

### Requirement: Android flexible download

On Android, while Play downloads a flexible update the banner SHALL be hidden. When the download fails or is
cancelled, the update banner SHALL show again. When it finishes, in this run or an earlier one, the banner
SHALL read "Actualización descargada" with "REINICIAR", which installs the update and restarts the app.

#### Scenario: Downloading

- **GIVEN** the user accepted a flexible update
- **WHEN** Play is downloading it
- **THEN** no banner is shown

#### Scenario: Downloaded

- **WHEN** the flexible download finishes
- **THEN** the banner reads "Actualización descargada" with "REINICIAR" and a close button

#### Scenario: Restart

- **GIVEN** the "downloaded" banner is shown
- **WHEN** the user taps "REINICIAR"
- **THEN** Play installs the update and the app restarts on the new version

#### Scenario: Downloaded in an earlier run

- **GIVEN** a flexible update finished downloading and the app was closed before restarting
- **WHEN** the app starts again
- **THEN** the "downloaded" banner is shown, even if that version's notice was dismissed

#### Scenario: Close the downloaded banner

- **GIVEN** the "downloaded" banner is shown
- **WHEN** the user taps the close icon
- **THEN** the banner disappears until the next app start

#### Scenario: Download failed

- **GIVEN** a flexible update is downloading
- **WHEN** the download fails or is cancelled
- **THEN** the update banner with "ACTUALIZAR" is shown again

### Requirement: Android interrupted immediate update

On Android, when an immediate update started from the app was interrupted (the app was left during it), the app
SHALL resume it when it comes back to the foreground, as the legacy app did.

#### Scenario: Return during an immediate update

- **GIVEN** an immediate update started from the app is in progress
- **WHEN** the user leaves the app and comes back
- **THEN** Play's full-screen update is shown again

### Requirement: iOS update availability

On iOS, the app SHALL look itself up in the App Store by its bundle id, in the store of the device's region. An
update SHALL be available when the store version is newer than the installed one, comparing the dot-separated
numbers one by one (a missing part counts as 0), and the phone's iOS meets the store version's minimum. Debug
builds SHALL never show the banner.

#### Scenario: Newer major version

- **GIVEN** the installed version is 1.9.9
- **WHEN** the App Store has version 2.0
- **THEN** the banner is shown

#### Scenario: Same version with fewer parts

- **GIVEN** the installed version is 2.0.0
- **WHEN** the App Store has version 2.0
- **THEN** no banner is shown

#### Scenario: iOS too old

- **GIVEN** the App Store version requires a newer iOS than the phone has
- **WHEN** the home screen is first shown
- **THEN** no banner is shown

#### Scenario: Not in the store

- **WHEN** the lookup returns no result (the app is not published in that store)
- **THEN** no banner is shown

### Requirement: iOS update action

On iOS, "ACTUALIZAR" SHALL open the app's App Store page given by the lookup answer.

#### Scenario: Open the App Store

- **GIVEN** the banner is shown on iOS
- **WHEN** the user taps "ACTUALIZAR"
- **THEN** the app's page opens in the App Store

### Requirement: No legacy background check

The app SHALL NOT check for updates in the background, show an update notification, or ask for the notification
permission for updates. Updating from the legacy app SHALL NOT bring its periodic check back.

#### Scenario: Update from the legacy app

- **GIVEN** the legacy app had scheduled its 6-hourly update check
- **WHEN** the KMP app replaces it and runs for more than 6 hours
- **THEN** no update notification is shown
