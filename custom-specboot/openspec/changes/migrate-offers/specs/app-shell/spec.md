# Spec Delta

## MODIFIED Requirements

### Requirement: Tab contents

The "Highlighted" tab SHALL show the node's Highlighted list (current offers and news, capability
`highlighted`) and the "Entities" tab SHALL show the node's entities list. Until its unit is migrated, the
"Member card" tab SHALL show a placeholder saying the section is coming soon. Each tab SHALL keep its state
(such as the scroll position and, on "Entities", the applied filter) when the user switches tabs and comes
back.

#### Scenario: Highlighted shows the news

- **WHEN** the user selects "Highlighted"
- **THEN** the node's current offers and news are listed, and opening an item shows its detail; back
  returns to "Highlighted"

#### Scenario: Entities shows the entities list

- **WHEN** the user selects "Entities"
- **THEN** the node's entities list is shown

#### Scenario: Placeholder tab

- **WHEN** the user selects "Member card"
- **THEN** a "coming soon" placeholder is shown

#### Scenario: Back from the home screen

- **WHEN** the user presses back on the home screen with the drawer closed
- **THEN** the app is left
