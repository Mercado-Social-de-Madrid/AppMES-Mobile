# content-sync Specification

## Purpose

Keeps a local copy of the selected node's content so the app works offline, and guarantees that the
stored content always belongs to the selected node and to the language it is shown in.

## Requirements

### Requirement: Content language

Every request to the MES API SHALL carry the content language in `Accept-Language`. The content language
SHALL be the app language (`es` or `eu`) when the selected node enables it, and `es` otherwise.

#### Scenario: Basque app on a node that enables Basque

- **WHEN** the app language is `eu` and the selected node's enabled languages are `es` and `eu`
- **THEN** requests are sent with `Accept-Language: eu`

#### Scenario: Basque app on a node that does not enable Basque

- **WHEN** the app language is `eu` and the selected node only enables `es`
- **THEN** requests are sent with `Accept-Language: es`

#### Scenario: No node selected yet

- **WHEN** no node is selected (node-selection screen) and the app language is `eu`
- **THEN** requests are sent with `Accept-Language: eu`

### Requirement: Content is synced into local storage

The app SHALL download the selected node's content — its news, its categories, its active entities and its
offers — and store it on the device, and screens SHALL show the stored content. A sync SHALL run when the
app starts with a selected node and right after the user selects a node. Each kind of content SHALL succeed
or fail on its own: a failure of one SHALL NOT discard another that was downloaded.

#### Scenario: Sync on start

- **WHEN** the app starts with a selected node and the device is online
- **THEN** the node's news, categories, active entities and offers are downloaded and stored, and the
  Highlighted and entities lists show them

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

#### Scenario: Offers request fails

- **WHEN** during a sync the offers request fails and the other requests succeed
- **THEN** the stored offers stay unchanged, and the news, categories and entities are updated

#### Scenario: Offers of the previous node

- **WHEN** the user selects another node
- **THEN** the previous node's offers are no longer shown, and the new node's offers are stored after its
  sync

### Requirement: Stored content matches the current node and language

The device SHALL hold content for a single (node, content language) pair. When either differs from the
pair of the last sync — the user changed node, or the content language changed, including while the app
was closed — the stored content SHALL be deleted before new content is synced. A change of the app language
from the in-app language dialog SHALL trigger a sync at once. A change made outside the app while it is running
(the system's per-app language setting) SHALL trigger a sync when the app returns to the foreground.

#### Scenario: Language changed while the app was closed

- **WHEN** the news of a node was synced in `es`, and the app is relaunched with content language `eu`
- **THEN** the Spanish news is deleted and the news is synced again in `eu`

#### Scenario: Language changed while the app is running

- **WHEN** a node that enables `eu` is selected, its news is stored in `es`, and the user switches the app
  language to Basque in the system settings while the app is running
- **THEN** when the app is resumed the news is synced again in `eu`

#### Scenario: Language changed from the in-app dialog

- **WHEN** a node that enables `eu` is selected, its news is stored in `es`, and the user chooses "Euskara" in
  the language dialog
- **THEN** the Spanish news is deleted and the news is synced again in `eu` once, without waiting for a resume

#### Scenario: Response for a previous node arrives late

- **WHEN** a sync for node A is still running and the user selects node B
- **THEN** node A's response is not stored, and only node B's content is shown

### Requirement: One sync at a time

Sync requests SHALL NOT overlap: a sync requested while another is running SHALL start after the running
one finishes.

#### Scenario: Two syncs requested together

- **WHEN** a sync is requested while one is already running
- **THEN** the second sync starts after the first one finishes, and each item is stored once

### Requirement: Sync failures never crash the app

Network, server and unreadable-response failures SHALL be reported as failures of the sync and SHALL NOT
terminate the app. Cancelling a screen or the app SHALL stop its sync without reporting a failure.

#### Scenario: Server returns an unexpected body

- **WHEN** the news endpoint returns HTTP 200 with a body that cannot be read as news
- **THEN** the sync reports a failure, stored content is unchanged, and the app keeps running
