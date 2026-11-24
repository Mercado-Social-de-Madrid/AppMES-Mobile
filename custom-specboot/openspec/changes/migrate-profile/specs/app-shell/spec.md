# Spec Delta

## MODIFIED Requirements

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
