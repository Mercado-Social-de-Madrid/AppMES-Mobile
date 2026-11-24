# Proposal

## Why

The Entities tab only has the list: the legacy map view (`EntitiesMapFragment`, Google Maps) is missing. U5 is the
next unit in the inventory's order, now that U10 (favourites) is parked.

## What Changes

- **Map/list toggle** (legacy `menuItem_show_map_list`, `ic_map` / `ic_list`, "Mapa - Lista"): a toolbar action
  on the Entities tab, left of the search action, that swaps the list for a map and back. The choice is kept
  while the app runs (tab switches, opening an entity).
- **Map** (MapLibre Compose with OpenFreeMap vector tiles, inventory 7.3, replacing Google Maps and its API key):
  one `ic_marker_mes` marker per shown entity that has coordinates. The camera fits all markers with 20 dp
  padding whenever the shown entities change. There is no "my location", and no buildings or indoor maps.
- **Bubble, then detail** (user decision, 2026-11-24, as the legacy info window): tapping a marker shows a
  bubble with the entity's name over it; tapping the bubble opens the entity's detail. Back returns to the map.
- **Deliberate differences** (user decisions, 2026-11-24):
  - The map shows the same entities as the list: search results, categories and local filters. The legacy map
    reloaded the stored list and ignored the text search and categories.
  - Nearby markers are clustered into a count bubble; tapping it zooms in on its markers. The legacy map drew
    every marker.
- **Minor fixes** (recorded in doc 09):
  - Entities without coordinates are skipped (the legacy map would crash on them).
  - A single marker is fitted at a street-level zoom, not the maximum.
  - The map shows the OpenStreetMap attribution, which the tiles require.
- **Instance setting**: the map style URL is a new `mapStyleUrl` key in the git-ignored `instance.properties`
  (empty in the template), so a fork can use its own tile server.

## Capabilities

### New Capabilities

- `entities-map`: the Entities tab's map view. It covers the toggle, what the map shows and how, markers,
  clusters, the bubble and opening an entity, the camera, the loading, error and empty states, offline use,
  attribution and accessibility.

### Modified Capabilities

None. The list, the filter panel and the detail keep their requirements; the map reads the same filtered
entities.

## Non-goals

- "My location", routes, or a search on the map itself.
- Offline tiles: offline, the map shows its markers over whatever tiles are cached.
- Favourites on the map (U10 is parked).
- Self-hosting tiles, or settling OpenFreeMap's terms for the release: these stay on the plan (inventory 7.3).
- iOS checks that need a Mac: the MapLibre iOS framework, rendering and gestures (compiled on Linux only).

## Impact

- **`:shared`**: `features/entities/ui` (map view, toggle, ViewModel's view mode), a pure rule for markers and
  camera bounds in `features/entities/domain`, and `composeResources` (`map_list` in es and eu, the marker and
  toggle icons).
- **Build**: MapLibre Compose (approved in doc 01; version pinned in `libs.versions.toml`), and `mapStyleUrl` in
  `instance.properties`, its template and the generated `InstanceConfig`.
- **`iosApp`**: the MapLibre iOS framework, if the library needs it added in Xcode. That needs a Mac.
- **API**: none new; the same entities as U3.
- **Docs**: inventory (U5 row, §3, §4, §6, 7.3), plan, doc 01 (library in use), doc 05 (instance setting), doc
  09 (map, toggle, fixes), README (`mapStyleUrl` in the setup).
