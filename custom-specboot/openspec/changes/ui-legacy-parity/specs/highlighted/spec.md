# Spec Delta

## MODIFIED Requirements

### Requirement: Offer row

An offer in the Highlighted list SHALL show, as the legacy row, its banner image on the left (or the
default offer image when it has none or it cannot be loaded), its title, the name of its entity and, when it
has an end date, "Valid until: <dd/MM/yyyy>". An offer without a title SHALL show its entity's name as the
title, without repeating it. Offer rows SHALL be distinguishable from news rows by the news rows' highlighted
background, with no label.

#### Scenario: Offer with banner and end date

- **WHEN** a current offer by "Jabones Mami" has a banner and ends on 2027-11-20
- **THEN** its row shows the banner, its title, "Jabones Mami" and "Valid until: 20/11/2027"

#### Scenario: Offer without banner

- **WHEN** a current offer has no banner image
- **THEN** its row shows the default offer image

#### Scenario: Offer without title

- **WHEN** a current offer of "KUADERNOtaller" has no title
- **THEN** its row shows "KUADERNOtaller" as the title, once
