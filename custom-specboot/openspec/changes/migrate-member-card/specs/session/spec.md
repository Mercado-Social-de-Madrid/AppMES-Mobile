# Spec Delta

## MODIFIED Requirements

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
