# app-language Specification

## Purpose

Lets the user choose the app's language (Spanish or Basque) from inside the app, as the legacy app did, and keeps
that choice across launches and across the update from the legacy app.

## Requirements

### Requirement: Change language from the drawer

The drawer SHALL always offer "Change language" with the legacy language icon, right after "Change Social
Market", whatever the node and session. Choosing it SHALL close the drawer and open the language dialog.

#### Scenario: Open the language dialog

- **WHEN** the user opens the drawer and taps "Cambiar idioma"
- **THEN** the drawer closes and the language dialog is shown over the home screen

#### Scenario: Item order

- **WHEN** the drawer is open
- **THEN** "Cambiar idioma" is the item right after "Cambiar de Mercado Social"

### Requirement: Language dialog

The language dialog SHALL be the legacy single-choice list with no visible title and no buttons. It SHALL list
"Castellano" and "Euskara" (the same names in both app languages), with the current app language checked. Back
or a tap outside SHALL close it without a change. Screen readers SHALL announce it as "Change language", with
each row as a radio button.

#### Scenario: Current language checked

- **WHEN** the app language is Basque and the user opens the language dialog
- **THEN** "Castellano" and "Euskara" are listed and "Euskara" is checked

#### Scenario: Dismiss without choosing

- **WHEN** the language dialog is open and the user presses back or taps outside it
- **THEN** the dialog closes and the app language does not change

#### Scenario: Accessible dialog

- **WHEN** TalkBack or VoiceOver focuses the open dialog in Spanish
- **THEN** it is announced as "Cambiar idioma", and each row as a radio button that is checked or not

### Requirement: Choosing a language

Tapping a row SHALL close the dialog. Tapping the current language SHALL change nothing. Tapping the other language
SHALL switch the app's texts to it at once and keep the user on the home screen, with the same node and session.

#### Scenario: Switch to Basque

- **WHEN** the app is in Spanish on the "Entidades" tab and the user chooses "Euskara"
- **THEN** the dialog closes and the home screen is shown in Basque ("Entitateak", "Hizkuntza aldatu"), with the
  same node and the same logged-in account

#### Scenario: Choose the current language

- **WHEN** the app is in Spanish and the user chooses "Castellano"
- **THEN** the dialog closes, and nothing is synced or reloaded

### Requirement: Content follows the chosen language

After a language change, the content SHALL be synced again in the new content language, following the node's
fallback to Spanish. Content stored in the previous language SHALL NOT be shown with the new texts.

#### Scenario: Node with Basque content

- **WHEN** the selected node enables `es` and `eu` and the user switches the app to Basque
- **THEN** the news, categories, entities and offers are synced again in Basque

#### Scenario: Node without Basque content

- **WHEN** the selected node only enables `es` and the user switches the app to Basque
- **THEN** the texts of the app are in Basque, and the content stays in Spanish

### Requirement: Language choice persists

The chosen language SHALL be kept across app restarts and device restarts. With no choice made, the app language
SHALL be the phone's language when it is Spanish or Basque, and Spanish otherwise, on Android and iOS alike. A
choice made in the app or in the system's per-app setting SHALL always win over the phone's language.

#### Scenario: Relaunch keeps Basque

- **WHEN** the user chose "Euskara" and the app is closed and launched again
- **THEN** the app opens in Basque

#### Scenario: Fresh install

- **WHEN** the app is installed for the first time on a device in Spanish or English and no language was ever chosen
- **THEN** the app is in Spanish

#### Scenario: Basque phone without a choice

- **WHEN** the app runs on a phone whose language is Basque, no language was ever chosen, and the node enables `eu`
- **THEN** the texts and the content are in Basque, and the language dialog shows "Euskara" checked

#### Scenario: A choice wins over the phone's language

- **WHEN** the phone's language is Basque and the user chooses "Castellano" in the language dialog
- **THEN** the app is in Spanish, also after a relaunch

### Requirement: Legacy language choice carries over

On Android, a language chosen in the legacy app SHALL still be the app language after the update to this app, on
every supported Android version.

#### Scenario: Basque legacy user below Android 13

- **WHEN** a legacy user on Android 11 had chosen "Euskara" and installs this app as an update
- **THEN** the app opens in Basque

#### Scenario: Basque legacy user on Android 13 or later

- **WHEN** a legacy user on Android 14 had chosen "Euskara" and installs this app as an update
- **THEN** the app opens in Basque

### Requirement: Android system language setting

On Android 13 and later, the app SHALL appear in the system's per-app language setting with Spanish and Basque,
and a choice made there SHALL be the app language.

#### Scenario: Language chosen in the system settings

- **WHEN** on Android 13+ the user sets the app to Basque in Settings → Apps → Language and returns to the app
- **THEN** the app is shown in Basque, its content is synced again in the content language, and the language
  dialog shows "Euskara" checked
