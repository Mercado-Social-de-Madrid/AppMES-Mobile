# Proposal

> **Parked (user decision, 2026-11-24)**: the favourites feature is not defined at the product level yet, so this
> change is kept as planned but not applied. It records the legacy analysis, the server's observed fields and the
> decisions taken so far (D1–D6 and the three user answers in the proposal). Revisit the proposal with the product
> definition before `/openspec-apply-change`.

## Why

Logged-in members cannot mark favourite entities yet: the list rows have no star and the filter has no
"Solo favoritas" switch (both wait for U10, the next unit in the inventory's order). U10 is also the only
user of `PUT consumer/` now that U9 edits no account fields.

## What Changes

- **Star on each entity row** (legacy `row_entity` `img_starred`, `img_star_selectable`): shown only while
  logged in (person or entity); tapping it marks or unmarks the entity at once, with the legacy description
  "Marcar %s como entidad favorita".
- **"Solo favoritas" switch** (legacy `switch_only_favs`), first in the filter panel, only while logged in:
  keeps only favourite entities, on the device, after the other filters. With no text and no categories it
  works on the stored list, also offline.
- **Stored with the session**: the favourites are kept with the stored account. A person's come from the
  login's `fav_entities`; they are removed with the session (logout, node change, expiry). A session migrated
  from the legacy app keeps its favourites.
- **Sent for persons**: a person's favourites are sent with `PUT consumer/ {"fav_entities": [...]}` shortly
  after the last tap. They stay pending until the server accepts them, are retried at the next start, and a
  pending list is never replaced. Entities keep theirs on the device only, as in the legacy app.
- **Deliberate differences** (user decisions, 2026-11-24):
  - A tap changes only that entity. The legacy app rebuilt the list from the entities on screen, which
    dropped every favourite hidden by a search or filter, locally and on the server.
  - Favourites are sent shortly after a tap and retried, instead of once on leaving the screen with a failure
    only logged.
  - The start refresh never touches the favourites. In the legacy app it blanked them, because `consumer/`
    sends `favorites` and `provider/` sends none (test server, 2026-11-23).
- **Minor fixes** (recorded in doc 09): the star tells screen readers whether it is on. Unmarking an entity
  under "Solo favoritas" removes it from the list at once (the legacy list waited for the next resume).

## Capabilities

### New Capabilities

- `favourites`: marking and unmarking favourite entities, who sees the star, where favourites are stored and
  for how long, sending a person's favourites to the server (timing, pending, retry, same session), the
  legacy migration and the start refresh's rule.

### Modified Capabilities

- `entities-list`: the filter panel gains the "Solo favoritas" switch while logged in, and the local filters
  gain the favourites criterion.

## Non-goals

- Favourites anywhere but the entities list: entity detail, map (not migrated yet; it will apply the same
  filter when it lands), highlighted, offers.
- Reading the server's `favorites` field at refresh, or syncing an entity's favourites (`PUT provider/`):
  both need test credentials to check the API's behaviour.
- Changing `PUT consumer/`'s authorization: it carries the session token like every request and keeps its
  `TODO(auth)` note (inventory 7.8).
- iOS checks that need a Mac (compiled on Linux only).

## Impact

- **`:shared`**: a new `features/favourites` (RemoteDS for `PUT consumer/`, repository, toggle and sync use
  cases); `features/auth` (stored account, login mapping, legacy migration, `Account`); `features/entities`
  (row star, filter switch, `EntitiesFilter`, ViewModel); `shared/navigation/NavigationViewModel` (the
  delayed send and the start retry); `composeResources` (`only_favs`, `set_entity_fav`, es and eu, from the
  legacy app).
- **`:androidApp`** / **`iosApp`**: none.
- **Dependencies**: none new.
- **API**: `PUT consumer/`; untestable until new test credentials exist.
- **Docs**: inventory (U10 row, §4, §6, 7.8), plan, data model (stored favourites, `PUT consumer/`), doc 09
  (star, switch, the fixes).
