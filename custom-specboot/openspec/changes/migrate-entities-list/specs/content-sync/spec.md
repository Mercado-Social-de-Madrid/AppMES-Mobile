# Spec Delta

## MODIFIED Requirements

### Requirement: Content is synced into local storage

The app SHALL download the selected node's content — its news, its categories and its active entities —
and store it on the device, and screens SHALL show the stored content. A sync SHALL run when the app starts
with a selected node and right after the user selects a node. Each kind of content SHALL succeed or fail on
its own: a failure of one SHALL NOT discard another that was downloaded.

#### Scenario: Sync on start

- **WHEN** the app starts with a selected node and the device is online
- **THEN** the node's news, categories and active entities are downloaded and stored, and the news and
  entities lists show them

#### Scenario: Sync fails with stored content

- **WHEN** a sync fails (offline, timeout or server error) and content of the current node is stored
- **THEN** the stored content stays and keeps being shown

#### Scenario: Items removed on the server

- **WHEN** a sync succeeds and an item stored on the device is no longer returned by the API
- **THEN** that item is removed from the device

#### Scenario: Entity deactivated on the server

- **WHEN** a sync succeeds and a stored entity is now returned with `is_active: false`
- **THEN** that entity is removed from the device

#### Scenario: One kind of content fails

- **WHEN** during a sync the entities request fails and the news request succeeds
- **THEN** the new news is stored and shown, and the stored entities stay unchanged
