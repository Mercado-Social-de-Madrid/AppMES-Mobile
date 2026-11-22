# Spec Delta

## MODIFIED Requirements

### Requirement: Open an entity

Tapping an entity SHALL open its detail (capability `entity-detail`); back SHALL return to the list.

#### Scenario: Tap an entity

- **WHEN** the user taps an entity in the list or in search results
- **THEN** its detail is shown, and back returns to the list with its filter, order and scroll position
