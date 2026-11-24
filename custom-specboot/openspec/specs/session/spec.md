# session Specification

## Purpose

The member's session: logging in with the account of the selected Social Market, resetting a forgotten
password, keeping the session (and the account it belongs to) across launches, and ending it on logout,
on expiry, on a node change, or when its token is missing.

## Requirements

### Requirement: Login

The login screen SHALL ask for the e-mail and the password, and log in only when both are filled. It SHALL
have the standard top bar with a back arrow (on Android and iOS) above the legacy content: the logo, the
fields in a white card, a button that shows or hides the password, "Enter", "Remember password" and the
registration link. On success it SHALL store the session, greet the user with "Welcome!" and show the home
screen.

#### Scenario: Successful login

- **WHEN** the user enters a valid e-mail and password and taps "Enter"
- **THEN** the session is stored, "Welcome!" is shown and the home screen opens, with the account in the
  drawer

#### Scenario: Empty field

- **WHEN** the e-mail or the password is empty and the user taps "Enter"
- **THEN** no request is sent and the empty field is marked as required

#### Scenario: Login in progress

- **WHEN** the login request is running
- **THEN** a progress indicator is shown and "Enter" cannot be tapped again

#### Scenario: Show the password

- **WHEN** the user taps the eye button in the password field
- **THEN** the password is shown in clear text, and a second tap hides it again

#### Scenario: Leave the login screen

- **WHEN** the user taps the top bar's back arrow (on Android or iOS)
- **THEN** the login screen closes

### Requirement: Login errors

A failed login SHALL keep no session and keep the entered e-mail. Wrong credentials SHALL show "Access data
incorrect". Another message from the server SHALL be shown as sent; a failure with no message, or no
connection, SHALL show the generic error.

#### Scenario: Wrong password

- **WHEN** the server rejects the credentials (HTTP 400)
- **THEN** "Access data incorrect" is shown and no session is stored

#### Scenario: Unknown account

- **WHEN** the server answers with a message such as "Usuario no encontrado." (HTTP 404)
- **THEN** that message is shown and no session is stored

#### Scenario: Offline

- **WHEN** the device has no connection and the user taps "Enter"
- **THEN** the generic connection error is shown

### Requirement: Password reset

"Remember password" SHALL ask for the e-mail in a dialog and send the reset request. On success, a dialog
SHALL say the instructions were sent and offer "Go to email", which opens the device's mail app. A failure
SHALL show the server's message, or the generic error when there is none.

#### Scenario: Reset sent

- **WHEN** the user enters their e-mail in the "Remember password" dialog and taps "Send to email"
- **THEN** a dialog says the reset instructions were sent, with "Go to email" and "Back"

#### Scenario: Open the mail app

- **WHEN** the user taps "Go to email" in that dialog
- **THEN** the device's mail app opens

#### Scenario: Unknown e-mail

- **WHEN** the reset request fails without a message (HTTP 404, empty body)
- **THEN** the generic error is shown

### Requirement: Stored session

A successful login SHALL store the session token in the device's secure storage and the account (person
or entity, name, username, member id, profile image, guest account and its expiry, intercoop, active state) in
the app settings. The session SHALL survive app restarts, and every request to the MES API SHALL carry its token.

#### Scenario: Relaunch while logged in

- **WHEN** the user logged in and the app is closed and opened again
- **THEN** the user is still logged in and the drawer shows the account

#### Scenario: Token stored securely

- **WHEN** a session is stored
- **THEN** its token is in the secure storage and not in the plain settings

#### Scenario: Active state from the login

- **WHEN** the login answers `is_active: false` for the account
- **THEN** the stored account is not active; with `is_active: true`, or with neither `is_active` nor
  `inactive: true`, it is active

#### Scenario: Account stored by an earlier version

- **WHEN** the stored account was written before the active state was kept
- **THEN** it is read as active

### Requirement: Account refreshed on start

When the app starts with a session, the account SHALL be refreshed from the server (the person's or the
entity's profile) and the stored account updated with its name, profile image, member id and, when the
profile sends it, active state. A failed refresh SHALL keep the stored account.

#### Scenario: Name changed on the web

- **WHEN** the member changed their name on the web and opens the app while logged in
- **THEN** the drawer shows the new name

#### Scenario: Refresh offline

- **WHEN** the app starts offline with a session
- **THEN** the stored account is still shown and the user stays logged in

#### Scenario: Member deactivated

- **WHEN** the start refresh's profile sends `is_active: false` for an account stored as active
- **THEN** the stored account is no longer active

#### Scenario: Profile without the active state

- **WHEN** the start refresh's profile sends neither `is_active` nor `inactive`
- **THEN** the stored active state is kept

### Requirement: Logout

"Cerrar sesión" in the profile (capability `profile`) SHALL end the session: the token and the account SHALL
be removed from the device, and the drawer SHALL show the logged-out buttons.

#### Scenario: Logout

- **WHEN** a logged-in user taps "Cerrar sesión" in the profile
- **THEN** the session is removed and the drawer shows "Login" and "Register"

### Requirement: Session expiry

When the MES API rejects the session token (HTTP 401 on a request that carried it), the session SHALL end
as on logout and the login screen SHALL open.

#### Scenario: Token revoked on the server

- **WHEN** a request with the session token answers 401
- **THEN** the session is removed and the login screen is shown

### Requirement: Logout on node change

Selecting a different Social Market SHALL end the session, because an account belongs to one node.
Reselecting the node that is already selected SHALL keep it.

#### Scenario: Change node while logged in

- **WHEN** a logged-in user of Madrid selects Aragón
- **THEN** the session is removed and Aragón's drawer shows the logged-out buttons

#### Scenario: Reselect the same node

- **WHEN** a logged-in user opens node selection and selects the node that is already selected
- **THEN** the user stays logged in

### Requirement: Session kept when updating from the legacy app

On the first launch after updating from the legacy app, a session the legacy app stored SHALL be migrated:
its token into the secure storage and its account into the app settings. The legacy stored session SHALL
then be deleted. An unreadable legacy session SHALL be deleted and leave the user logged out.

#### Scenario: Legacy user logged in

- **WHEN** a member logged in to the legacy app updates to this app and opens it
- **THEN** they are still logged in with the same account, and the legacy plain-text copy is gone

#### Scenario: Unreadable legacy session

- **WHEN** the legacy stored session cannot be read
- **THEN** it is deleted and the user is logged out

### Requirement: Account without a token

Account data stored without a session token (for example, restored from a backup, which never includes
the secure storage) SHALL count as logged out and SHALL be deleted when the app starts.

#### Scenario: Restored from a backup

- **WHEN** the app starts with a stored account and no token
- **THEN** the user is logged out and the stored account is deleted

### Requirement: Keyboard closes on submit

Submitting a form of this capability — "Enter" on the login screen, "Send to email" in the password-reset
dialog, or the keyboard's own done or send action in any of their fields — SHALL close the software keyboard
before the request is sent, whatever its outcome.

#### Scenario: Enter

- **WHEN** the keyboard is open on the login screen and the user taps "Enter"
- **THEN** the keyboard closes, and the login runs (or the empty fields are marked)

#### Scenario: Keyboard action

- **WHEN** the user presses the keyboard's done action in the password field
- **THEN** the keyboard closes and the login runs

#### Scenario: Password reset

- **WHEN** the keyboard is open in the password-reset dialog and the user taps "Send to email"
- **THEN** the keyboard closes and the reset request is sent

### Requirement: Localized session texts

The login, password-reset and account texts SHALL be shown in the app language (Spanish or Basque),
reusing the legacy app's texts where they exist.

#### Scenario: Basque app

- **WHEN** the app language is Basque and the login screen is open
- **THEN** it shows "Sartu", "Pasahitza" and "Pasahitza gogoratu"
