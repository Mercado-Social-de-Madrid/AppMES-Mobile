# news Specification

## Purpose

Shows the selected node's news ("Noticias del MES"), stored on the device so it can be read offline: a
list of news items and a detail view of each one with its full text and "more info" link.

## Requirements

### Requirement: News list

The node's stored news SHALL be listed in the Highlighted list (capability `highlighted`), together with
the current offers, newest first by publication date. Each news item SHALL show its title, its publication
date as `dd/MM/yyyy`, its short description as plain text, and its banner image when it has one.

#### Scenario: News ordered by date

- **WHEN** the stored news has items published on 2026-11-19, 2026-11-12 and 2024-05-21
- **THEN** they are listed in that order, with dates shown as `19/11/2026`, `12/11/2026` and `21/05/2024`

#### Scenario: Short description with HTML

- **WHEN** an item's short description is `<p>Os esperamos el pr&oacute;ximo <strong>s&aacute;bado</strong></p>`
- **THEN** the list shows `Os esperamos el próximo sábado`, without tags or entities

#### Scenario: Item without banner

- **WHEN** an item's banner image is empty or missing
- **THEN** the item is shown without an image and without a broken-image placeholder

#### Scenario: Relative and absolute banner paths

- **WHEN** an item's banner image is a relative path such as `news/abc.jpg`
- **THEN** the image is loaded from the server's media URL followed by that path; an absolute `http(s)`
  URL is loaded as is

### Requirement: News detail

Selecting an item SHALL open its detail, showing the title, the publication date, the banner image when
present, and the full description rendered from its HTML with working links. The detail SHALL be read from
the device and SHALL update if a sync changes the item while it is open.

#### Scenario: Open a news item

- **WHEN** the user selects a news item in the list
- **THEN** its detail opens with the title, date, banner and formatted full description

#### Scenario: Item removed by a sync while open

- **WHEN** a sync removes the item that is open in the detail
- **THEN** the detail shows a "news not found" message instead of stale content

### Requirement: More-info link

When an item has a more-info text, the detail SHALL show a button with that text. Pressing it SHALL open
the more-info URL in the browser. A web address without a scheme (such as `elarenero.org`) SHALL be
opened with `https://`. A value that is not a web address (empty, an email address, free text) SHALL show
an "invalid link" message instead of opening anything.

#### Scenario: Valid URL

- **WHEN** the more-info URL is `https://form.jotform.com/262663089030355` and the user presses the button
- **THEN** that page opens in the browser

#### Scenario: URL without scheme

- **WHEN** the more-info URL is `elarenero.org`
- **THEN** `https://elarenero.org` opens in the browser

#### Scenario: Not a web address

- **WHEN** the more-info URL is `coordinacion@mercadosocial.madrid` or empty
- **THEN** an "invalid link" message is shown and nothing opens

#### Scenario: No more-info text

- **WHEN** an item has no more-info text
- **THEN** no more-info button is shown

### Requirement: Localized texts

Every text of the news and node-selection screens SHALL be available in Spanish and Basque, reusing the
legacy app's texts where they exist.

#### Scenario: Basque app

- **WHEN** the app language is Basque
- **THEN** the screen titles, empty-state, error and "invalid link" messages are shown in Basque
