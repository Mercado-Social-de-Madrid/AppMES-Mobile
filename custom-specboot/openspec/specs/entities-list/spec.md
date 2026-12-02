# entities-list Specification

## Purpose

The "Entities" tab: the selected node's active entities, stored on the device so they can be browsed
offline, in a random order, with a text search (semantic, on the server), a category filter and filters for
benefits and the balance badge.

## Requirements

### Requirement: Entities list

The entities list SHALL show the stored active entities of the selected node. Each item SHALL show the
entity's cover image, its name and the names of its categories. The cover image SHALL be the first photo
of its gallery, or else its profile image, or else a default banner. Relative image paths SHALL be resolved
against the server's media URL.

#### Scenario: Entity with gallery

- **WHEN** an entity has gallery photos and a profile image
- **THEN** its item shows the first gallery photo

#### Scenario: Entity without gallery

- **WHEN** an entity has no gallery photos but has a profile image
- **THEN** its item shows the profile image

#### Scenario: Entity without images

- **WHEN** an entity has neither gallery photos nor a profile image, or its image cannot be loaded
- **THEN** its item shows the default banner

#### Scenario: Relative image path

- **WHEN** the API returns an image path such as `photos/x.jpg`
- **THEN** the image is loaded from the media URL followed by that path

#### Scenario: Inactive entity

- **WHEN** the API returns an entity with `is_active: false`
- **THEN** it is not shown in the list, in search results or in filtered results

### Requirement: Categories

The node's categories SHALL be stored with the other content, in the order the API returns them, and SHALL
be attached to the entities by id. An entity item SHALL show its categories' names in the entity's order,
separated by commas. The category line SHALL be hidden when none of the entity's categories is known.

#### Scenario: Entity with categories

- **WHEN** an entity references two stored categories, "Alimentación" and "Librería"
- **THEN** its item shows "Alimentación, Librería"

#### Scenario: Unknown or missing categories

- **WHEN** an entity has no categories, or only ids that are not among the stored categories
- **THEN** its item shows no category line

#### Scenario: Categories in the content language

- **WHEN** the content language is Basque and the node enables it
- **THEN** the category names are shown as the API returns them for Basque

### Requirement: Random order

The unfiltered list SHALL be shown in a random order. The order SHALL be drawn when the list is first shown
for a node in an app session, and SHALL stay the same while the user switches tabs, opens an entity and
comes back, removes a filter, or a sync updates the stored entities; entities added by a sync SHALL take a
place in the order without moving the others. A new order SHALL be drawn after the app is restarted and
when the node changes.

#### Scenario: Two launches

- **WHEN** the app is started twice with the same stored entities
- **THEN** the list is very likely shown in a different order each time

#### Scenario: Sync while the list is shown

- **WHEN** the list is shown and a sync stores one new entity and removes another
- **THEN** the removed entity disappears, the new one appears, and the other entities keep their relative
  order

#### Scenario: Back from an entity

- **WHEN** the user opens an entity and goes back
- **THEN** the list keeps its order and scroll position

### Requirement: Filter panel

The tab's top bar SHALL have a search action that opens the filter panel, a side panel that slides in from
the right below the toolbar, as in the legacy app. The panel SHALL offer a text search field with an
information button explaining the semantic search, a "With benefits for members" switch, a "With badge"
switch, the node's categories as checkboxes in the stored order, and at the bottom "Apply filters" and a
remove-filter button. Tapping the search action again, swiping the panel to the right, tapping the dimmed area
or going back SHALL close the panel without applying its changes.

#### Scenario: Open the panel

- **WHEN** the user taps the search action
- **THEN** the filter panel opens with the currently applied filter, and the node's categories unchecked
  when no category is filtered

#### Scenario: Semantic search explanation

- **WHEN** the user taps the information button next to the search field
- **THEN** a dialog explains the semantic search

#### Scenario: Close the panel without applying

- **WHEN** the panel is open and the user taps the search action again, swipes the panel to the right, taps the
  dimmed area or goes back
- **THEN** the panel closes, and the applied filter and the list stay as they were

### Requirement: Apply and remove a filter

The panel SHALL have an "Apply filters" button, which closes the panel and shows the filtered list, and a
"Remove filter" button, which clears every field, closes the panel and shows the unfiltered list. While a
filter is applied, the search action SHALL show that a filter is active.

#### Scenario: Apply a filter

- **WHEN** the user turns on "With badge" and taps "Apply filters"
- **THEN** the panel closes, the filtered list is shown and the search action shows an active filter

#### Scenario: Remove the filter

- **WHEN** a filter is applied and the user taps "Remove filter"
- **THEN** the panel closes and the unfiltered list is shown in the session's order

#### Scenario: Filter kept across tabs

- **WHEN** a filter is applied and the user switches to another tab and back
- **THEN** the filtered list and the active-filter indication are still shown

### Requirement: Server-side search and category filter

When the applied filter has search text or a category selection, the app SHALL request the node's
entities from the server with that text and those categories, and SHALL show the response in the server's
order, without storing it. Selecting none or all of the categories SHALL mean no category filter. Blank
search text SHALL mean no text filter.

#### Scenario: Text search

- **WHEN** the user applies the search text "pan"
- **THEN** the entities the server returns for "pan" are shown in the server's order, and the stored
  entities are unchanged

#### Scenario: Category filter

- **WHEN** the user checks two categories and applies
- **THEN** the server is asked for the entities in either category, and they are shown in the server's
  order

#### Scenario: All categories checked

- **WHEN** the user checks every category and applies, with no other criteria
- **THEN** the unfiltered stored list is shown

#### Scenario: Search while offline or failing

- **WHEN** a search or category filter is applied and the request fails
- **THEN** an error is shown with a retry that repeats the same request, and the applied filter is kept

#### Scenario: Search in progress

- **WHEN** a search request is running
- **THEN** a loading indicator is shown instead of the previous results

### Requirement: Local filters

"With benefits for members" SHALL keep only entities with an active benefit, and "With badge" SHALL keep
only entities with a balance badge link. They SHALL be applied on the device, after the server-side
filters. A filter with only these criteria SHALL be applied to the stored list in the session's order,
without a request, so it also works offline.

#### Scenario: Benefits only

- **WHEN** the user turns on "With benefits for members" and applies, with no text and no categories
- **THEN** only stored entities with an active benefit are shown, in the session's order, also offline

#### Scenario: Search plus badge

- **WHEN** the user searches "pan" with "With badge" on
- **THEN** only the server's results for "pan" that have a balance badge link are shown, in the server's
  order

### Requirement: Search-result markers

An entity returned by a text search with match information SHALL show a marker: one for an exact match of
the searched word and another for a semantic match. Tapping the marker SHALL explain the result: for an
exact match, that the word was found in the entity's name, description or products and services; for a
semantic match, that it was found by semantic similarity, with the level (low, medium or high, or "---" when
unknown).

#### Scenario: Exact match

- **WHEN** a search result has `exact_match: true`
- **THEN** it shows the exact-match marker, and tapping it shows the exact-match explanation

#### Scenario: Semantic match

- **WHEN** a search result has `exact_match: false`, a similarity and `similarity_level: "medium"`
- **THEN** it shows the semantic marker, and tapping it shows the explanation with level "medium"

#### Scenario: Unfiltered list

- **WHEN** the unfiltered list is shown
- **THEN** no item shows a marker

### Requirement: Entities list states

The tab SHALL show a loading indicator while the first sync runs with nothing stored, an error with a retry
when nothing is stored and the last sync of entities failed, and a "no entity found with those criteria"
message when the list, filtered or not, is empty.

#### Scenario: First sync in progress

- **WHEN** no entities are stored and a sync is running
- **THEN** a loading indicator is shown

#### Scenario: First sync fails

- **WHEN** no entities are stored and the sync of entities failed
- **THEN** an error message is shown with a retry, and retrying runs the sync again

#### Scenario: Nothing matches

- **WHEN** the applied filter matches no entity
- **THEN** the "no entity found with those criteria" message is shown

#### Scenario: Offline with stored entities

- **WHEN** the app starts offline and entities of the node are stored
- **THEN** the stored entities are shown

### Requirement: Open an entity

Tapping an entity SHALL open its detail (capability `entity-detail`); back SHALL return to the list.

#### Scenario: Tap an entity

- **WHEN** the user taps an entity in the list or in search results
- **THEN** its detail is shown, and back returns to the list with its filter, order and scroll position

### Requirement: Filter follows the node

Changing the node SHALL remove the applied filter, show the new node's entities and categories, and draw a
new order.

#### Scenario: Node changed with a filter applied

- **WHEN** a filter is applied and the user selects another node
- **THEN** the new node's unfiltered list is shown, the active-filter indication is gone, and the panel
  lists the new node's categories

### Requirement: Localized entities texts

Every text of the entities tab, the filter panel and the explanations SHALL be available in Spanish and
Basque, following the app language, with Spanish as the fallback.

#### Scenario: Basque app

- **WHEN** the app language is Basque
- **THEN** the panel shows "Bilatu", "Kategoriak" and "Iragazkiak aplikatu"

### Requirement: Keyboard closes on submit

Submitting the filter panel — "Apply filters", "Remove filter", or the keyboard's search action in its text
field — SHALL close the software keyboard before the filter is applied or removed.

#### Scenario: Apply filters

- **WHEN** the keyboard is open on the filter panel's text field and the user taps "Apply filters"
- **THEN** the keyboard closes and the filter is applied

#### Scenario: Keyboard search action

- **WHEN** the user presses the keyboard's search action in the filter panel's text field
- **THEN** the keyboard closes and the filter is applied

#### Scenario: Remove filter

- **WHEN** the keyboard is open on the filter panel and the user taps "Remove filter"
- **THEN** the keyboard closes and the filter is removed
