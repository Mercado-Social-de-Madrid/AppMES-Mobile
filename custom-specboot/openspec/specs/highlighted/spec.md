# highlighted Specification

## Purpose

The "Highlighted" list: the selected node's current offers and its news in one list, newest first, read
from the device so it can be browsed offline, with states that cover both kinds of content.

## Requirements

### Requirement: Highlighted list

The Highlighted list SHALL show the node's stored news and current offers together, ordered by published
date, newest first. An item whose published date cannot be read SHALL be listed after the dated ones.
Selecting a news item SHALL open the news detail, and selecting an offer SHALL open the offer detail.

#### Scenario: Offers and news merged by date

- **WHEN** an offer was published on 2026-11-20, a news item on 2026-11-19 and another offer on
  2026-10-01, and both offers are current
- **THEN** they are listed in that order

#### Scenario: Expired offer left out

- **WHEN** a stored offer has ended
- **THEN** it is not in the list, and the news and current offers are

#### Scenario: Open an offer

- **WHEN** the user selects an offer in the list
- **THEN** its detail opens, and back returns to the list at the same position

#### Scenario: Open a news item

- **WHEN** the user selects a news item in the list
- **THEN** the news detail opens, and back returns to the list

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

### Requirement: Highlighted list states

The list SHALL show a loading indicator while a sync runs and nothing is listed; an error with a retry
action when the last sync failed for the news or the offers and nothing is listed; and, otherwise when
nothing is listed, the message that there are no news or offers yet. When any item is listed, it SHALL be
shown whatever the last sync did.

#### Scenario: First sync in progress

- **WHEN** the user has just selected a node and its first sync is running
- **THEN** a loading indicator is shown instead of the empty message

#### Scenario: Nothing to show

- **WHEN** the sync succeeds and the node has no news and no current offers
- **THEN** the list says there are no news or offers yet

#### Scenario: Only offers

- **WHEN** the node has no news and has current offers
- **THEN** the offers are listed and no empty message is shown

#### Scenario: Offers sync fails with news stored

- **WHEN** the offers request fails and news is stored
- **THEN** the news is listed and no error replaces it

#### Scenario: Nothing stored and the sync fails

- **WHEN** nothing is stored and the last sync failed for the news or the offers
- **THEN** an error is shown with a retry action, and retrying runs the sync again

### Requirement: Localized Highlighted texts

The Highlighted list's texts SHALL be shown in the app language (Spanish or Basque), reusing the legacy
app's texts where they exist.

#### Scenario: Basque app

- **WHEN** the app language is Basque and the list is empty
- **THEN** the empty message is shown in Basque
