# Spec Delta

## MODIFIED Requirements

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
