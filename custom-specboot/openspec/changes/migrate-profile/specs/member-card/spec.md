# Spec Delta

## MODIFIED Requirements

### Requirement: Member card contents

When a member is logged in, the tab SHALL show their card: the profile image (round, or the default avatar when
there is none or it fails to load), the name (name and surnames for a person), the member type, "Número de
socia: <member id>", the QR code and the MES logo. The card SHALL update when the stored account changes.

#### Scenario: Person with a profile image

- **WHEN** a logged-in person with a profile image and member id 1234 selects "Member card"
- **THEN** the card shows their round profile image, their name and surnames, their member type,
  "Número de socia: 1234", a QR code and the MES logo

#### Scenario: No profile image

- **WHEN** the logged-in member has no profile image, or it cannot be loaded
- **THEN** the card shows the default avatar

#### Scenario: Account refreshed

- **WHEN** the card is shown and the start refresh brings a new name
- **THEN** the card shows the new name without leaving the tab

#### Scenario: New profile image

- **WHEN** the member opens the profile from the card, uploads a new profile image and goes back
- **THEN** the card shows the new image

#### Scenario: Logout while on the card

- **WHEN** the user opens the profile from the card and taps "Cerrar sesión"
- **THEN** the card tab is shown again, with the logged-out view
