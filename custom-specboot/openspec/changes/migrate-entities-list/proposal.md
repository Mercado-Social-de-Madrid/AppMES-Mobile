# Proposal

## Why

The home screen opens on the "Entities" tab, which is still a placeholder. Units U2 (categories) and U3
(entities list, search and filters) of `docs/migration/inventory.md` port the legacy app's main screen
(`EntitiesFragment` with its list and its right-hand filter drawer). U4 (detail), U5 (map) and U10
(favourites) build on them.

## What Changes

- **Categories** of the selected node are synced into local storage with the other content, and attached to
  the entities by id. The legacy bundled default set is not ported: the legacy app never managed to read it
  (wrapped object read as a list), and its ids are obsolete.
- **Entities** of the selected node are synced into local storage. The list shows each entity's cover
  image, name and category names, in a random order that is drawn once per session and per node. A sync
  does not reshuffle the list.
- **Inactive entities** (`is_active: false`) are hidden from the list and from search results. This is a
  deliberate change: the legacy app showed them.
- **Filter panel** opened from the tab's top bar. It has:
  - a text search field, with the semantic-search explanation;
  - "With benefits for members" and "With badge" switches;
  - the node's categories as checkboxes;
  - "Apply" and "Remove filter" buttons.
- **How filters run:**
  - Text and categories are filtered on the server. Results come in the server's order and are not stored.
  - Benefits and badge are filtered locally, after the server filters.
  - A filter with only local criteria applies to the stored list, so it also works offline. The legacy app
    asked the server even then.
- **Search-result marker**: exact-match and semantic results carry an icon. Tapping it explains the
  result: exact match, or the similarity level.
- **States**:
  - loading on the first sync;
  - "no entity found" when nothing matches;
  - an error with a retry when nothing is stored and the sync failed;
  - a failed search shows an error with a retry.
- **Tapping an entity** opens a detail placeholder until U4. A node change clears the filter and draws a new
  order.
- **Legacy data**: `shared_categories_saved` and `shared_entities_cache` are removed (dropped caches).
- **UI tests**: Compose Multiplatform's UI test module joins the approved catalog (approved 2026-11-21).
  The entities screen is covered by UI tests.

## Capabilities

### New Capabilities

- `entities-list`: the entities tab. It covers the stored list and its order, categories, search and
  filters, the search-result markers, and the list states.

### Modified Capabilities

- `content-sync`: the sync now also stores the node's categories and its active entities.
- `app-shell`: the "Entities" tab shows the entities list instead of a placeholder.

## Non-goals

- Entity detail (U4), with its benefit, gallery, "open in maps" and balance badge. The tap opens a
  placeholder.
- Map view and the list/map toggle (U5).
- Favourites: the star and the "Only favourites" switch need a session (U7, U10).
- Pull-to-refresh (the news list has none either; syncs run as in `content-sync`).
- Category colours in the UI: stored for the map (U5), not shown (the legacy filter commented them out).

## Impact

- **Modules**: `:shared` (commonMain, androidMain, tests, composeResources). `:androidApp` and `iosApp`
  are unchanged.
- **Code**:
  - new `features/categories/` and `features/entities/`;
  - Room schema version 2 (two tables, `AutoMigration` 1→2) and a `database/converters.kt`;
  - `RefreshAllDataUseCase` syncs and clears the two new kinds of content;
  - home Entities tab wiring and a placeholder detail route;
  - `LegacyDataMigration`.
- **API** (read-only): `nodes/{n}/categories/` and `nodes/{n}/providers/?search=&categories__in=`.
- **Dependencies**: `org.jetbrains.compose.ui:ui-test` (Compose Multiplatform version), for tests only.
- **Data**: about 1 MB per sync for the largest node (215 entities); rows keep only the list's fields
  plus coordinates.
