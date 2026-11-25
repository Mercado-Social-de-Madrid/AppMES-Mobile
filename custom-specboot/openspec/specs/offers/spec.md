# offers Specification

## Purpose

The selected node's offers: which ones are current, and the offer detail with its banner, validity,
discount, description and a link to the entity that makes it, read from the device so it works offline.

## Requirements

### Requirement: Current offers

An offer SHALL count as current when it is active and its end date is today or later, or it has no end
date. Only current offers SHALL be listed anywhere in the app. "Today" SHALL be the device's local date.
An end date that cannot be read SHALL count as no end date.

#### Scenario: Active offer ending in the future

- **WHEN** an active offer ends tomorrow
- **THEN** it is current

#### Scenario: Offer ending today

- **WHEN** an active offer's end date is today
- **THEN** it is current

#### Scenario: Expired offer

- **WHEN** an active offer ended yesterday
- **THEN** it is not current and is not listed

#### Scenario: Inactive offer

- **WHEN** an offer is inactive, whatever its end date
- **THEN** it is not current and is not listed

#### Scenario: Offer without an end date

- **WHEN** an active offer has no end date
- **THEN** it is current

### Requirement: Offer detail

Opening an offer SHALL show its detail, titled "Offer": the offer's title, its banner image when it has
one, the name of the entity that makes it, "Valid until: <dd/MM/yyyy>" when it has an end date, and its
description formatted from HTML with tappable links. An offer without a title SHALL show its entity's name
instead. The detail SHALL be read from the device, so it opens offline, and update when a sync changes it.
When the detail is opened for an offer that is not stored (a push notification can announce one before the
next sync), the app SHALL fetch that offer of the selected node from the server and store it, showing a
loading indicator meanwhile. It SHALL say the offer is not available only when the server does not have it or
the request fails.

#### Scenario: Open an offer

- **WHEN** the user opens an offer with a banner, an entity, an end date of 2027-11-20 and an HTML
  description
- **THEN** the detail shows the title, the banner, the entity's name, "Valid until: 20/11/2027" and the
  formatted description

#### Scenario: Offer without banner

- **WHEN** the offer has no banner image
- **THEN** the detail shows no image and the rest is unchanged

#### Scenario: Offer without title or description

- **WHEN** the offer has no title and an empty description
- **THEN** the detail shows the entity's name as the title and no description

#### Scenario: Offer removed while open

- **WHEN** a sync removes the offer whose detail is open
- **THEN** the detail says the offer is not available, and back returns to where it was opened

#### Scenario: Link in the description

- **WHEN** the user taps a web link in the offer's description
- **THEN** the page opens in the in-app browser

#### Scenario: Offer announced by a push and not stored yet

- **WHEN** the user opens an offer push for an offer the device has not synced yet, while online
- **THEN** the detail shows a loading indicator, then the offer, which is now stored on the device

#### Scenario: Offer not stored and offline

- **WHEN** the user opens an offer push for an offer that is not stored while the device is offline
- **THEN** the detail says the offer is not available

### Requirement: Offer discount

The offer detail SHALL show the offer's discount: the discount percentage when it is above 0, and the
discounted price in euros when it is above 0. A value that is 0 or missing SHALL not be shown, and with
neither the detail SHALL show no discount.

#### Scenario: Percentage only

- **WHEN** the offer's discount percentage is 10 and its discounted price is 0
- **THEN** the detail shows a 10% discount and no price

#### Scenario: Percentage and price

- **WHEN** the offer's discount percentage is 15 and its discounted price is 12.5
- **THEN** the detail shows a 15% discount and a discounted price of 12,50 €

#### Scenario: No discount

- **WHEN** the offer's discount percentage and discounted price are both 0 or missing
- **THEN** no discount is shown

### Requirement: Offer banner full screen

Tapping the offer's banner SHALL open it full screen; back SHALL return to the offer detail.

#### Scenario: Tap the banner

- **WHEN** the user taps the banner of an offer
- **THEN** the image opens full screen, and back returns to the offer detail

### Requirement: Offer's entity

Tapping the entity's name in the offer detail SHALL open that entity's detail. When the entity is not
stored on the device (for example, it is no longer active), its detail SHALL say the entity is not
available.

#### Scenario: Open the entity

- **WHEN** the user taps the entity's name in an offer's detail
- **THEN** the entity's detail opens, and back returns to the offer

#### Scenario: Entity not stored

- **WHEN** the offer's entity is not among the stored entities and the user taps its name
- **THEN** the entity detail says the entity is not available

### Requirement: Localized offer texts

The offer texts SHALL be shown in the app language (Spanish or Basque), reusing the legacy app's texts
where they exist.

#### Scenario: Basque app

- **WHEN** the app language is Basque and the user opens an offer
- **THEN** the detail's title and its "Valid until" label are shown in Basque
