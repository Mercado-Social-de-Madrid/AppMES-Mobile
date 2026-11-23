# Spec Delta

## MODIFIED Requirements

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
