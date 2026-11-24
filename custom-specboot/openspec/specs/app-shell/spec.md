# app-shell Specification

## Purpose

The app's main frame: the home screen with its bottom bar, and the navigation drawer whose items and
links depend on the selected node, plus the app's "What's new" notes and version.

## Requirements

### Requirement: Home screen tabs

The home screen SHALL show a bottom bar with, in this order, "Member card", "Entities" and "Highlighted".
"Member card" SHALL be shown only when the selected node enables the member card. The home screen SHALL
open on the "Entities" tab. After a login started from the home screen (the drawer or the "Member card" tab), it
SHALL show the tab that was selected before the login.

#### Scenario: Node with member card

- **WHEN** the home screen opens and the selected node enables the member card
- **THEN** the bottom bar shows "Member card", "Entities" and "Highlighted", and "Entities" is selected

#### Scenario: Node without member card

- **WHEN** the home screen opens and the selected node does not enable the member card
- **THEN** the bottom bar shows only "Entities" and "Highlighted"

#### Scenario: Member card disabled while on its tab

- **WHEN** the "Member card" tab is selected and a sync reports that the node no longer enables it
- **THEN** the tab disappears and "Entities" is selected

#### Scenario: Login from the member card

- **WHEN** the user logs in from the "Member card" tab's "Entrar" button
- **THEN** the home screen shows "Member card", with the member's card

#### Scenario: Login from the drawer

- **WHEN** the user opens the drawer on "Highlighted" and logs in from its "Login"
- **THEN** the home screen shows "Highlighted" (the legacy app opened "Entities")

#### Scenario: Login after a session expiry

- **WHEN** the session expired, the login screen opened alone, and the user logs in
- **THEN** the home screen opens on "Entities"

### Requirement: Navigation drawer

The home screen SHALL have a menu button that opens a navigation drawer below the toolbar, which stays
visible, as in the legacy app. Back SHALL close the drawer when it is open. Choosing a drawer item SHALL close
the drawer. The drawer SHALL end with the node's social profiles and, at the bottom, the app version, without
covering each other.

#### Scenario: Open and close the drawer

- **WHEN** the user taps the menu button and then presses back
- **THEN** the drawer opens and then closes, and the home screen stays on the same tab

#### Scenario: Drawer below the toolbar

- **WHEN** the user opens the drawer
- **THEN** the toolbar stays visible above it, and its menu button turns into a back arrow that closes the
  drawer

### Requirement: Drawer follows the selected node

The drawer's items SHALL reflect the selected node's current data, and SHALL update when a sync brings
new data for the node or the user selects another node.

#### Scenario: Sync changes the node's links

- **WHEN** a sync reports that the selected node now has a website
- **THEN** the drawer shows the website item without restarting the app

### Requirement: Account header

The drawer SHALL show an account header only when the selected node allows self-registration. Logged out,
it SHALL offer "Login", which opens the login screen, and "Register", which opens the registration screen.
Logged in, it SHALL show the account (capability `session`) as the legacy header does: the profile image
(or the default avatar), the name, "Market: <node name>", for a guest account its notice with its expiry date,
and an arrow; tapping the header SHALL open the profile (capability `profile`). The header SHALL NOT offer
"Logout": logout is in the profile, as in the legacy app.

#### Scenario: Node allows self-registration

- **WHEN** the drawer opens on a node that allows self-registration
- **THEN** the header with "Login" is shown, and tapping it opens the login screen

#### Scenario: Node without self-registration

- **WHEN** the drawer opens on a node that does not allow self-registration
- **THEN** no account header is shown

#### Scenario: Logged in

- **WHEN** a logged-in person opens the drawer on Madrid
- **THEN** the header shows their profile image or the default avatar, name and surname, "Market: Madrid"
  and the arrow, and no "Logout"

#### Scenario: Guest account

- **WHEN** the logged-in person has a guest account valid until 2027-01-31
- **THEN** the header also shows "Guest account. Valid until: 31/01/2027"

#### Scenario: My profile

- **WHEN** the user taps the logged-in header
- **THEN** the drawer closes and the profile ("Cuenta") opens

### Requirement: Social Market information page

When the selected node has an information page, the drawer SHALL show the item "Social Market: <node
name>", which opens that page in the in-app browser. Without an information page the item SHALL be hidden.

#### Scenario: Node with an information page

- **WHEN** the user taps "Social Market: Madrid"
- **THEN** Madrid's information page opens in the in-app browser, and closing it returns to the home screen

#### Scenario: Node without an information page

- **WHEN** the drawer opens on a node without an information page
- **THEN** the item is not shown

### Requirement: Change the Social Market from the drawer

The drawer SHALL offer "Change Social Market", which opens the legacy node dialog over the home screen:
"Select Social Market", one button per node, the warning that changing node logs the user out, and "Back".
Choosing a node SHALL close the dialog and show the home screen on the "Entities" tab with the chosen node's
content. "Back" or back SHALL close the dialog without changing the node.

#### Scenario: Change node from the drawer

- **WHEN** the user taps "Change Social Market" and selects Navarra
- **THEN** the dialog closes and the home screen is shown on "Entities" for Navarra, and back leaves the app

#### Scenario: Cancel the change

- **WHEN** the user taps "Change Social Market" and presses back or taps "Back"
- **THEN** the dialog closes and the home screen stays on the same node

### Requirement: Contact links

Under "Contact", the drawer SHALL show "E-mail" when the node has a contact e-mail and "Website" when it has
a website. "E-mail" SHALL open a new e-mail to that address with the subject "Contact from the app"
(localized). "Website" SHALL open the site in the in-app browser. With neither, "Contact" SHALL be hidden.

#### Scenario: Write to the node

- **WHEN** the user taps "E-mail" on a node with a contact e-mail
- **THEN** the device's e-mail app opens a new message to that address with the localized subject

#### Scenario: No e-mail app

- **WHEN** the user taps "E-mail" and the device has no app that handles e-mail
- **THEN** a message says that no app can open the link, and the app keeps running

#### Scenario: Node without contact data

- **WHEN** the node has neither a contact e-mail nor a website
- **THEN** the "Contact" section is not shown

### Requirement: Node social profiles

The drawer SHALL show the selected node's social profiles, each as its logo with the profile name as its
accessible label. Tapping one SHALL open its link in the in-app browser. Logos given as a path relative to
the server SHALL be loaded from the server's media location.

#### Scenario: Profiles shown

- **WHEN** the drawer opens on a node with YouTube and Instagram profiles
- **THEN** both logos are shown, and tapping YouTube opens its URL in the in-app browser

#### Scenario: Relative logo path

- **WHEN** a profile's logo is the relative path `logos_redes_sociales/youtube.png`
- **THEN** the logo is loaded from the server's media location

#### Scenario: Node without profiles

- **WHEN** the node has no social profiles
- **THEN** no profile row is shown

### Requirement: Web links open in the in-app browser

Web links (`http`, `https`) opened anywhere in the app SHALL open in an in-app browser (a browser tab shown
over the app, with a way to close it). Other links, such as `mailto:`, SHALL be handed to the system.

#### Scenario: News more-info link

- **WHEN** the user taps a news item's web more-info link
- **THEN** the page opens in the in-app browser

### Requirement: What's new

Under "About the app", the drawer SHALL show "What's new", which opens a dialog with the notes of every
version that has them, newest first, each under its version name.

#### Scenario: Read all notes

- **WHEN** the user taps "What's new"
- **THEN** a dialog lists the notes of each version, newest first

### Requirement: What's new after an update

When the app starts on a version that has notes and that version's notes have not been shown on this
device, the app SHALL show them once in a dialog titled "What's new in this version". A version without
notes SHALL show nothing.

#### Scenario: First start after an update with notes

- **WHEN** the app starts for the first time on a version that has notes
- **THEN** the dialog with that version's notes is shown, and it is not shown again on later starts

#### Scenario: Version without notes

- **WHEN** the app starts on a version that has no notes
- **THEN** no dialog is shown

#### Scenario: Update from the legacy app

- **WHEN** the app starts for the first time on an Android device where the legacy app recorded which
  version's notes it had shown
- **THEN** that legacy record is removed and does not affect which notes are shown

### Requirement: App version

The drawer SHALL show the installed app's version name.

#### Scenario: Version shown

- **WHEN** the drawer opens
- **THEN** the installed version name (for example "5.0.0") is shown at the bottom

### Requirement: Localized shell texts

Every text of the home screen and the drawer SHALL be available in Spanish and Basque, following the app
language, with Spanish as the fallback.

#### Scenario: Basque app

- **WHEN** the app language is Basque
- **THEN** the tabs and drawer items are shown in Basque (for example "Entitateak", "Merkatu Soziala
  Aldatu")

### Requirement: Home tab contents

The "Highlighted" tab SHALL show the node's Highlighted list (current offers and news, capability
`highlighted`), the "Entities" tab SHALL show the node's entities list and the "Member card" tab SHALL show the
member card (capability `member-card`). Each tab SHALL keep its state (such as the scroll position and, on
"Entities", the applied filter) when the user switches tabs and comes back.

#### Scenario: Highlighted shows the news

- **WHEN** the user selects "Highlighted"
- **THEN** the node's current offers and news are listed, and opening an item shows its detail; back
  returns to "Highlighted"

#### Scenario: Entities shows the entities list

- **WHEN** the user selects "Entities"
- **THEN** the node's entities list is shown

#### Scenario: Member card tab

- **WHEN** the user selects "Member card"
- **THEN** the member card is shown, or the logged-out view when no one is logged in

#### Scenario: Back from the home screen

- **WHEN** the user presses back on the home screen with the drawer closed
- **THEN** the app is left
