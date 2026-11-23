# Spec Delta

## MODIFIED Requirements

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

## REMOVED Requirements

### Requirement: Tab contents

**Reason**: It pinned the "Member card" placeholder ("Placeholder tab"), which this change replaces with the member
card. OpenSpec cannot drop one scenario from a modified requirement, so the requirement is replaced as a whole.
**Migration**: "Home tab contents" below, the same text without the placeholder.

## ADDED Requirements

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
