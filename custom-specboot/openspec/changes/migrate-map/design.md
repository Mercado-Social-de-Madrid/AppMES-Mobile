# Design

## Context

See proposal.md for the why and the user decisions. The current state that shapes the approach:

- `EntitiesViewModel` produces one `UiState` (loading, entities, error, filter, categories) from the stored list or
  a server search, already filtered (U3). The map needs those same entities: it adds a view, not a data path.
- The tab's toolbar actions are `EntitiesTopBarActions` (drawn by the home screen) and the filter panel is
  `EntitiesFilterOverlay`. Both read the same ViewModel through the home navigation entry.
- `Provider.latitude` / `longitude` are `Double?`.
- Instance URLs come only from the git-ignored `instance.properties`. Gradle validates them and generates
  `InstanceConfig`; `ApiEndpoint` checks them at startup (doc 05, the no-hardcoded-URL rule).
- MapLibre Compose is approved in doc 01 and inventory 7.3. It is pre-1.0, so the version is pinned. The project
  is on Kotlin 2.4.20, Compose Multiplatform 1.12.1, Android `minSdk` 24, and is tested on Android 8.1 and 15
  emulators that render in software.

## Goals / Non-Goals

**Goals:**

- The map is a second view of the existing `UiState`, with no new data source.
- The marker selection and camera rules are pure functions tested on the JVM; the MapLibre wiring stays thin.
- No map URL in versioned files.

**Non-Goals:**

- A map abstraction to swap libraries later: MapLibre Compose is already common code on both platforms.
- Custom tile caching.

## Decisions

### D1. MapLibre Compose, pinned, spiked first

The catalog gets `maplibre-compose` (version pinned in `libs.versions.toml`) in `commonMain`. Task 1.3 picks the
newest release whose Compose and Kotlin requirements match the project's (as FileKit's was in U9). It renders
the OpenFreeMap style on the **Android 8.1 and 15 emulators** (software rendering needs OpenGL ES 3, so this is
the first thing to prove), measures the APK size per ABI, and finds out what iOS needs. If MapLibre's iOS
framework must be added to the Xcode project (Swift Package), the step is written into `iosApp` and the docs; it
can only be checked on a Mac. If the library cannot render on either emulator, stop and ask the user.

*Alternative*: MapCompose MP, rejected in inventory 7.3.

### D2. `mapStyleUrl` instance setting

- `instance.properties` gains `mapStyleUrl=`, documented in the template with an empty value: an https URL of a
  MapLibre style JSON.
- Gradle validates it as https and generates `InstanceConfig.MAP_STYLE_URL`.
- Koin binds a `MapStyle(url)` value. The `MapStyle` init checks the URL as `ApiEndpoint` does, so a bad value
  fails at startup.
- `EntitiesViewModel` takes `MapStyle` and puts its URL in `UiState`. The screen never reads `InstanceConfig`.
- The developer's own `instance.properties` gets OpenFreeMap's style URL. It is never written into a versioned
  file, not even as an example.

*Alternative*: a literal OpenFreeMap URL in code. Rejected because a fork may self-host the tiles, and 7.3
leaves OpenFreeMap's terms to confirm before release.

### D3. View mode in the ViewModel

`UiState.view: EntitiesView` (`List` / `Map`) is held in the `SavedStateHandle`, like the filter. It therefore
survives tab switches, opening an entity and process death, and a new app session starts with a new ViewModel
on `List`. A node change keeps the view; the filter reset of U3 updates the markers. `onToggleView()` flips it.

### D4. Pure rules: places and camera target

In `features/entities/domain/EntitiesMap.kt`:

- `List<Provider>.mapPlaces(): List<MapPlace>` (id, name, latitude, longitude). It skips a null, NaN or
  out-of-range coordinate and keeps the list's order.
- `cameraTarget(places): CameraTarget`, which returns one of:
  - `None`: no places, so the camera stays;
  - `Point(lat, lng, zoom = 16.0)`: one place, or every place at the same point;
  - `Bounds(south, west, north, east)`: anything else.

  `MapRulesTest` pins all of this.
- `placesKey(places)` is the set of ids, so the screen refits only when the shown entities change, not on a
  recomposition or a return from the detail.

### D5. Rendering: one GeoJSON source with clustering

```mermaid
flowchart TB
  S[UiState.entities] --> P[mapPlaces]
  P --> G[GeoJSON source<br/>cluster = true]
  G --> C[cluster circle + count layers]
  G --> M[marker symbol layer<br/>ic_marker_mes]
  M -- click --> B[bubble overlay in Compose]
  C -- click --> Z[zoom in to the cluster]
  B -- click --> D[onEntityClick → detail]
```

- **Source**: one GeoJSON source of points with properties `id` and `name`, `cluster = true`, a cluster radius
  of about the marker's width (tuned in task 4.2), and no clustering beyond street zoom.
- **Layers**:
  - clusters: a `Purple` circle with a white ring and a white bold count, sized by count steps (task 1.2). The
    count's font is read from the loaded style's own symbol layers (a bold one first): a font the tile server
    lacks stops the whole source tile from rendering (task 1.3). Until one is known, no count is drawn;
  - single points: a symbol layer with the legacy `ic_marker_mes` (`image(painter, size = 34 dp)`), anchored at its
    bottom, overlap allowed.
- **Cluster click**: animate to the cluster's expansion zoom (`GeoJsonSourceHandle.getClusterExpansionZoom`, task 1.3),
  centred on the cluster; 2 levels in if it answers null.
- **Marker click**: sets the screen's `selectedPlaceId` (`rememberSaveable`; screen-local UI state, like U3's
  search-match dialog).
- **Map click elsewhere**: clears `selectedPlaceId`.
- **Bubble**: a Compose overlay placed at the marker's screen position (the camera's projection), recomputed as
  the camera moves. It is the legacy info window: a white card (2 dp corners, 2 dp elevation) with a tail pointing at the marker and the name in the system font, bold, 15 sp, black (task 1.2, measured in 5.5), announced as a button.
  Tapping it calls `onEntityClick(provider)`. It is hidden when the place is no longer shown.

### D6. Camera owned by the screen, saved across navigation

The map state is hoisted in `EntitiesContent`. `rememberMapState` is itself `rememberSaveable` and saves the camera
(task 1.3), so a return from the detail shows the same camera. A `LaunchedEffect(placesKey)` applies
`cameraTarget` with 20 dp padding only when `placesKey` differs from the last fitted key, which is also saved. A
user's pans and zooms are therefore kept until the shown entities change (spec "Camera fitted to the markers").

### D7. Toolbar action

`EntitiesTopBarActions` draws the map/list `IconButton` before the search action (legacy `orderInCategory` 200
before 300). It uses the legacy `ic_map` (xhdpi 57 px, 28.5 dp, like `ic_search`) and `ic_list` (xhdpi 48 px, 24
dp), tinted as the search icon, with `contentDescription = map_list`.

### D8. Map states

`EntitiesContent` keeps its `when`: `loading` and `error` branches are shared by both views. Otherwise it draws
the list or the map. On the map, an empty `state.entities` is the map with no markers, not `EntitiesEmptyView`
(spec "Map states"). The search-match marker and its dialog stay list-only.

## Risks / Trade-offs

- [MapLibre may not render on the software-rendered emulators, especially Android 8.1] → task 1.3 proves it
  before anything else. If it fails, stop and ask; options are a GPU-backed emulator for the map checks or a
  device.
- [Pre-1.0 API: clicks, clusters or the projection may differ from this design] → D5's shapes are intent;
  task 1.3 records the actual API. A missing piece (for example the expansion zoom) has a stated fallback.
- [Native binaries add several MB per ABI] → measured in 1.3 and added to the plan's size review (item 10).
- [iOS: framework linking, rendering and gestures cannot be checked on Linux] → compile only; the Mac list in
  the plan gets the map.
- [OpenFreeMap terms and availability] → the URL is an instance setting; the release checklist (7.3) keeps
  "confirm terms or self-host".
- [The bubble overlay lags the marker during fast pans] → acceptable; it follows the camera's position flow.
  If it is visibly off, a symbol-layer label is the fallback, without the button semantics, and the user is
  told.

## Migration Plan

- Developers add `mapStyleUrl` to their `instance.properties`. The build fails, naming the key, until they do
  (as U12's keys do). The README's setup gets the line.
- No Room or Settings change. Rollback: revert the commit.
