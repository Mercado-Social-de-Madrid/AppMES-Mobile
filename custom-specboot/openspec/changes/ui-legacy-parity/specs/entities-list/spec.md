# Spec Delta

## MODIFIED Requirements

### Requirement: Filter panel

The tab's top bar SHALL have a search action that opens the filter panel, a side panel that slides in from
the right below the toolbar, as in the legacy app. The panel SHALL offer a text search field with an
information button explaining the semantic search, a "With benefits for members" switch, a "With badge"
switch, the node's categories as checkboxes in the stored order, and at the bottom "Apply filters" and a
remove-filter button.

#### Scenario: Open the panel

- **WHEN** the user taps the search action
- **THEN** the filter panel opens with the currently applied filter, and the node's categories unchecked
  when no category is filtered

#### Scenario: Semantic search explanation

- **WHEN** the user taps the information button next to the search field
- **THEN** a dialog explains the semantic search
