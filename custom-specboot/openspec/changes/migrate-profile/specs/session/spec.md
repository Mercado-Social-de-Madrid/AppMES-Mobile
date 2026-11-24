# Spec Delta

## MODIFIED Requirements

### Requirement: Logout

"Cerrar sesión" in the profile (capability `profile`) SHALL end the session: the token and the account SHALL
be removed from the device, and the drawer SHALL show the logged-out buttons.

#### Scenario: Logout

- **WHEN** a logged-in user taps "Cerrar sesión" in the profile
- **THEN** the session is removed and the drawer shows "Login" and "Register"
