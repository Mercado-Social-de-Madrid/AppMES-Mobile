# Spec Delta

## MODIFIED Requirements

### Requirement: News list

The node's stored news SHALL be listed in the Highlighted list (capability `highlighted`), together with
the current offers, newest first by publication date. Each news item SHALL show, as the
legacy row, its banner image on the left (or the default news image), its title and "Published: <dd/MM/yyyy>",
on the highlighted background that tells news apart from offers. The short description is not shown in the
list.

#### Scenario: News ordered by date

- **WHEN** the stored news has items published on 2026-11-19, 2026-11-12 and 2024-05-21
- **THEN** they are listed in that order, with dates shown as "Published: 19/11/2026", "Published: 12/11/2026"
  and "Published: 21/05/2024"

#### Scenario: Short description with HTML

- **WHEN** an item's short description is `<p>Os esperamos el pr&oacute;ximo <strong>s&aacute;bado</strong></p>`
- **THEN** the list does not show it (the legacy row has no description); the detail shows the full text

#### Scenario: Item without banner

- **WHEN** an item's banner image is empty or missing
- **THEN** the item shows the default news image

#### Scenario: Relative and absolute banner paths

- **WHEN** an item's banner image is a relative path such as `news/abc.jpg`
- **THEN** the image is loaded from the server's media URL followed by that path; an absolute `http(s)`
  URL is loaded as is
