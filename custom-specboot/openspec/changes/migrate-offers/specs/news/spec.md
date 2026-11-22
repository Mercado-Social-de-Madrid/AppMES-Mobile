# Spec Delta

## MODIFIED Requirements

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

## REMOVED Requirements

### Requirement: News list states

**Reason**: The news no longer has a list of its own: it is shown in the Highlighted list with the offers,
whose loading, empty and error states cover both kinds of content.
**Migration**: See `highlighted`, "Highlighted list states". Stored news is still always shown, and a
failure of the news sync still shows an error only when nothing is listed.
