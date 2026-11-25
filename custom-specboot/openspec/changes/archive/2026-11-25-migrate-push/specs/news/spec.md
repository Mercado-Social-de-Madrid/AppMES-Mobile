# Spec Delta

## MODIFIED Requirements

### Requirement: News detail

Selecting an item SHALL open its detail, showing the title, the publication date, the banner image when
present, and the full description rendered from its HTML with working links. The detail SHALL be read from
the device and SHALL update if a sync changes the item while it is open. When the detail is opened for an
item that is not stored (a push notification can announce one before the next sync), the app SHALL fetch that
item of the selected node from the server and store it, showing a loading indicator meanwhile. It SHALL say
"news not found" only when the server does not have it or the request fails.

#### Scenario: Open a news item

- **WHEN** the user selects a news item in the list
- **THEN** its detail opens with the title, date, banner and formatted full description

#### Scenario: Item removed by a sync while open

- **WHEN** a sync removes the item that is open in the detail
- **THEN** the detail shows a "news not found" message instead of stale content

#### Scenario: Item announced by a push and not stored yet

- **WHEN** the user opens a news push for an item the device has not synced yet, while online
- **THEN** the detail shows a loading indicator, then the item, which is now stored on the device

#### Scenario: Item not stored and offline

- **WHEN** the user opens a news push for an item that is not stored while the device is offline
- **THEN** the detail shows the "news not found" message
