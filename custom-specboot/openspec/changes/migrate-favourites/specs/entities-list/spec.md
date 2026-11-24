# Spec Delta

## MODIFIED Requirements

### Requirement: Filter panel

The tab's top bar SHALL have a search action that opens the filter panel, a side panel that slides in from
the right below the toolbar, as in the legacy app. The panel SHALL offer a text search field with an
information button explaining the semantic search, a "Solo favoritas" switch (only while logged in), a "With
benefits for members" switch, a "With badge" switch, the node's categories as checkboxes in the stored order,
and at the bottom "Apply filters" and a remove-filter button.

#### Scenario: Open the panel

- **WHEN** the user taps the search action
- **THEN** the filter panel opens with the currently applied filter, and the node's categories unchecked
  when no category is filtered

#### Scenario: Semantic search explanation

- **WHEN** the user taps the information button next to the search field
- **THEN** a dialog explains the semantic search

#### Scenario: Favourites switch while logged in

- **WHEN** a logged-in member opens the filter panel
- **THEN** "Solo favoritas" is shown above "With benefits for members"

#### Scenario: Favourites switch logged out

- **WHEN** nobody is logged in and the user opens the filter panel
- **THEN** no "Solo favoritas" switch is shown

### Requirement: Local filters

"Solo favoritas" SHALL keep only the logged-in member's favourite entities (capability `favourites`), "With
benefits for members" SHALL keep only entities with an active benefit, and "With badge" SHALL keep only
entities with a balance badge link. They SHALL be applied on the device, after the server-side filters. A
filter with only these criteria SHALL be applied to the stored list in the session's order, without a request,
so it also works offline. Unmarking a favourite while "Solo favoritas" is applied SHALL remove it from the
list at once. When the session ends, "Solo favoritas" SHALL be removed from the applied filter.

#### Scenario: Benefits only

- **WHEN** the user turns on "With benefits for members" and applies, with no text and no categories
- **THEN** only stored entities with an active benefit are shown, in the session's order, also offline

#### Scenario: Search plus badge

- **WHEN** the user searches "pan" with "With badge" on
- **THEN** only the server's results for "pan" that have a balance badge link are shown, in the server's
  order

#### Scenario: Favourites only

- **WHEN** a logged-in member turns on "Solo favoritas" and applies, with no text and no categories
- **THEN** only their stored favourite entities are shown, in the session's order, also offline

#### Scenario: Search plus favourites

- **WHEN** a logged-in member searches "pan" with "Solo favoritas" on
- **THEN** only the server's results for "pan" that are favourites are shown, in the server's order

#### Scenario: Unmark under favourites only

- **WHEN** "Solo favoritas" is applied and the member unmarks one of the listed entities
- **THEN** that entity leaves the list at once

#### Scenario: Session ends with favourites only

- **WHEN** "Solo favoritas" is the only applied criterion and the session ends
- **THEN** the unfiltered list is shown and the search action shows no active filter
