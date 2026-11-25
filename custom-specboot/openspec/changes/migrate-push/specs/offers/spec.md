# Spec Delta

## MODIFIED Requirements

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
