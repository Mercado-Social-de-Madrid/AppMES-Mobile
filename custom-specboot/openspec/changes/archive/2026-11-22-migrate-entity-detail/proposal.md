# Proposal

## Why

Tapping an entity opens a "coming soon" placeholder since U3. The detail is where members find an
entity's benefit, contact and location, so it is the next unit in the inventory's order (U4). It also
brings two inventory decisions: benefits are public (7.1) and "open in maps" works with any maps app (7.2).

## What Changes

- **Entity detail screen** (legacy `EntityInfoActivity` + `EntityInfoPresenter`), read from the stored
  entity, so it works offline:
  - a photo gallery with a full-screen pager; logo, name and categories; short description, description
    and products and services (the API sends HTML);
  - contact buttons (website, e-mail, phone, map) and social profiles;
  - the balance badge;
  - the benefit;
  - the entity's offers.
- **Public benefit** (7.1): an active benefit is shown to everyone. Both texts (for members and for
  entities) are shown, with in person / online, the discount code, the link and an intercoop note. The
  legacy session checks are dropped.
- **Benefit link**: a web address opens in the in-app browser. An e-mail address opens a mail whose
  subject names the request; the member id is added in U7, when sessions exist. Anything else shows
  "invalid link".
- **Offers**: only active offers that have not ended, each with its image, title and "valid until" date.
  They are not tappable yet: U6 adds the offer detail. **Behaviour change**: the legacy app also listed
  expired and inactive offers.
- **Open in maps** (7.2), a new `MapLauncher` platform service:
  - **Android**: a `geo:` link, so every maps app is offered. With none, OpenStreetMap opens in the
    in-app browser.
  - **iOS**: a picker with Apple Maps and the installed maps apps.
- **Balance badge**: the node's badge image, shown when the entity has a balance URL. Tapping it opens
  that URL. The node gains its `balance_badge` field.
- **Storage**: the providers table gains the detail fields. Database version 3, with an `AutoMigration`.
  The sync already downloads these fields with the list, so no new request is made.

## Capabilities

### New Capabilities

- `entity-detail`: the entity detail screen, its gallery, contact actions, balance badge, public benefit
  and offers, and opening a location in a maps app.

### Modified Capabilities

- `entities-list`: "Open an entity" opens the detail instead of the placeholder.

## Non-goals

- The offer detail, tapping an offer, and offers in "Highlighted" (U6).
- The member id in the benefit e-mail subject. It arrives with sessions in U7.
- Favourites (U10) and the entities map (U5).
- Zoom in the full-screen gallery: the legacy app has none.
- Personal and administrative fields the API also sends (`cif`, `member_id`, `owner`, `legal_form`,
  `registration_date`): the detail never showed them, so they are not stored.

## Impact

- **`:shared`**:
  - `features/entities` (detail ViewModel, screen, gallery, mappers, DTO fields, Room columns);
  - `features/nodes` (badge field);
  - a new `util/MapLauncher` interface with Android and iOS implementations, bound in `platformModule`;
  - `database` (version 3, JSON converters);
  - routes and navigation;
  - `composeResources` (legacy es/eu strings, plus new ones that need a Basque review).
- **`iosApp`**: `Info.plist` gains the maps apps' schemes in `LSApplicationQueriesSchemes`.
- **`androidApp`**: none. The `geo:` intent needs no manifest `<queries>` entry, because the app does not
  check for handlers before launching.
- **Dependencies**: none new. The HTML texts use the HTML converter the news already uses.
- **Data compatibility**: no legacy preference keys belong to U4.
- **Docs**: inventory U4, plan, doc 05 (`MapLauncher`), data model.
