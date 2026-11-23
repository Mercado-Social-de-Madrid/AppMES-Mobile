# Spec Delta

## ADDED Requirements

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
