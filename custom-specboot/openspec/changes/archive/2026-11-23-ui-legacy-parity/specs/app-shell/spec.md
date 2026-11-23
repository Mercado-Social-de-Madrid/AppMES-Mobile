# Spec Delta

## MODIFIED Requirements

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

### Requirement: Account header

The drawer SHALL show an account header only when the selected node allows self-registration. Logged out,
it SHALL offer "Login", which opens the login screen, and "Register", which opens the registration screen.
Logged in, it SHALL show the account (capability `session`) as the legacy header does: the profile image
(or the default avatar), the name, "Market: <node name>", for a guest account its notice with its expiry date,
and an arrow; tapping the header SHALL open the profile. Until the profile is migrated it SHALL also offer
"Logout".

#### Scenario: Node allows self-registration

- **WHEN** the drawer opens on a node that allows self-registration
- **THEN** the header with "Login" is shown, and tapping it opens the login screen

#### Scenario: Node without self-registration

- **WHEN** the drawer opens on a node that does not allow self-registration
- **THEN** no account header is shown

#### Scenario: Logged in

- **WHEN** a logged-in person opens the drawer on Madrid
- **THEN** the header shows their profile image or the default avatar, name and surname, "Market: Madrid",
  the arrow and "Logout"

#### Scenario: Guest account

- **WHEN** the logged-in person has a guest account valid until 2027-01-31
- **THEN** the header also shows "Guest account. Valid until: 31/01/2027"

#### Scenario: My profile

- **WHEN** the user taps the logged-in header
- **THEN** a "coming soon" placeholder opens (the profile arrives with its own unit)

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
