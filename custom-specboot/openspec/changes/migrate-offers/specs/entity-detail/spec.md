# Spec Delta

## MODIFIED Requirements

### Requirement: Entity offers

The detail SHALL list the entity's current offers: those that are active and whose end date is today or
later, or that have no end date. Each offer SHALL show its image (or the default image), its title and, when
it has an end date, "Valid until: <dd/MM/yyyy>". With no current offers, the section SHALL say "This
entity has no active offers right now". Tapping an offer SHALL open its offer detail (capability `offers`).

#### Scenario: Current and expired offers

- **WHEN** the entity has one active offer ending in the future, one that ended yesterday and one inactive
  offer
- **THEN** only the first offer is listed

#### Scenario: Offer ending today

- **WHEN** an active offer's end date is today
- **THEN** it is listed with "Valid until" and today's date

#### Scenario: No current offers

- **WHEN** all the entity's offers have ended
- **THEN** the section says the entity has no active offers right now

#### Scenario: Tap an offer

- **WHEN** the user taps one of the entity's offers
- **THEN** its offer detail opens, and back returns to the entity detail

#### Scenario: Offer not stored yet

- **WHEN** the user taps an offer that the stored offers do not contain (the offers sync has not run or
  failed)
- **THEN** the offer detail says the offer is not available
