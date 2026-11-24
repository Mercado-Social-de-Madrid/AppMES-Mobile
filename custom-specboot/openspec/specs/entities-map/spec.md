# entities-map Specification

## Purpose

The Entities tab's map view: the entities the tab shows, placed on a map of the selected Social Market's area,
with each one reachable from its marker.

## Requirements

### Requirement: Map and list toggle

The Entities tab's top bar SHALL have a map/list action, to the left of the search action. On the list, it SHALL
show the map icon and switch to the map; on the map, it SHALL show the list icon and switch to the list. The
chosen view SHALL be kept while the app runs: across tab switches, opening an entity and coming back, and
changes of the filter. A new app session SHALL start on the list.

#### Scenario: Switch to the map

- **WHEN** the user taps the map action on the list
- **THEN** the map is shown and the action shows the list icon

#### Scenario: Back to the list

- **WHEN** the user taps the list action on the map
- **THEN** the list is shown, with its scroll position, and the action shows the map icon

#### Scenario: View kept across tabs

- **WHEN** the map is shown and the user switches to another tab and back
- **THEN** the map is still shown

#### Scenario: New session

- **WHEN** the app is closed on the map and opened again
- **THEN** the Entities tab shows the list

### Requirement: Map contents

The map SHALL show a marker for each entity the list would show (capability `entities-list`: the stored list
or the search results, with the applied categories and local filters) that has both a latitude and a longitude.
Entities without coordinates SHALL be left out of the map. Applying or removing a filter SHALL update the
markers.

#### Scenario: Unfiltered

- **WHEN** no filter is applied and the user opens the map
- **THEN** every stored entity with coordinates has a marker

#### Scenario: Search on the map

- **WHEN** the map is shown and the user applies the search text "pan"
- **THEN** only the server's results for "pan" that have coordinates have markers

#### Scenario: Local filter

- **WHEN** "With badge" is applied and the user opens the map
- **THEN** only entities with a balance badge link and coordinates have markers

#### Scenario: Entity without coordinates

- **WHEN** a shown entity has no latitude or no longitude
- **THEN** it has no marker and the map is drawn normally

### Requirement: Clusters

Markers that would overlap at the current zoom SHALL be drawn as one cluster showing how many entities it holds.
Tapping a cluster SHALL zoom in on its entities. Zooming in SHALL split clusters into markers.

#### Scenario: Dense area

- **WHEN** many entities are close together at the fitted zoom
- **THEN** they are drawn as clusters with their counts

#### Scenario: Tap a cluster

- **WHEN** the user taps a cluster of 12 entities
- **THEN** the map zooms in on them, showing smaller clusters or single markers

### Requirement: Marker bubble and entity detail

Tapping a marker SHALL show a bubble with the entity's name above it, and only one bubble at a time. Tapping
the bubble SHALL open the entity's detail (capability `entity-detail`). Back SHALL return to the map with the
same camera. Tapping the map elsewhere SHALL close the bubble.

#### Scenario: Tap a marker

- **WHEN** the user taps the marker of "Panadería La Espiga"
- **THEN** a bubble with "Panadería La Espiga" appears above it and the detail does not open

#### Scenario: Tap the bubble

- **WHEN** the bubble of "Panadería La Espiga" is shown and the user taps it
- **THEN** its detail opens, and back returns to the map where it was

#### Scenario: Another marker

- **WHEN** a bubble is shown and the user taps another marker
- **THEN** the first bubble closes and the other entity's bubble appears

#### Scenario: Tap elsewhere

- **WHEN** a bubble is shown and the user taps an empty part of the map
- **THEN** the bubble closes

### Requirement: Camera fitted to the markers

When the map is shown, and whenever the shown entities change, the camera SHALL fit every marker on screen
with a margin of 20 dp. A single marker SHALL be centred at a street-level zoom. With no markers, the camera
SHALL stay where it was. The user's own pans and zooms SHALL be kept until the shown entities change.

#### Scenario: Fit on open

- **WHEN** the user opens the map with stored entities across the node's area
- **THEN** all their markers are on screen

#### Scenario: One result

- **WHEN** a search leaves one entity with coordinates
- **THEN** its marker is centred at street level

#### Scenario: Back from a detail

- **WHEN** the user zoomed in, opened an entity from its bubble and came back
- **THEN** the camera is where the user left it

### Requirement: Map states

The map SHALL follow the list's states: a loading indicator while the first sync runs with nothing stored, or
while a search runs; the error with its retry when nothing is stored and the sync failed, or when a search
failed. A shown list with no entity with coordinates SHALL show the map with no markers.

#### Scenario: Search in progress

- **WHEN** a search request is running on the map view
- **THEN** a loading indicator is shown

#### Scenario: Search fails

- **WHEN** a search fails on the map view
- **THEN** the error and its retry are shown, and retrying repeats the search

#### Scenario: Nothing to place

- **WHEN** the applied filter matches no entity with coordinates
- **THEN** the map is shown with no markers

### Requirement: Map offline

Offline, the map SHALL still show the stored entities' markers, over the map tiles the device has cached. A
tile failing to load SHALL not show an error.

#### Scenario: Offline with stored entities

- **WHEN** the device is offline and the user opens the map
- **THEN** the markers of the stored entities are shown

### Requirement: Map tiles and attribution

The map SHALL use the vector tile style configured for the instance, with no API key. It SHALL show the
attribution its tiles require (OpenStreetMap contributors), reachable on the map.

#### Scenario: Attribution

- **WHEN** the map is shown
- **THEN** the attribution control is visible and opens the tiles' attribution

### Requirement: Accessible map

The map/list action SHALL be announced with the legacy "Mapa - Lista" label as a button. The bubble SHALL be
announced as a button with the entity's name. The map SHALL not be the only way to reach an entity: the list
stays available through the toggle.

#### Scenario: Screen reader on the toggle

- **WHEN** TalkBack focuses the map/list action
- **THEN** it reads "Mapa - Lista" and that it is a button

#### Scenario: Screen reader on the bubble

- **WHEN** TalkBack focuses the bubble of "Panadería La Espiga"
- **THEN** it reads "Panadería La Espiga" and that it is a button

### Requirement: Localized map texts

The map/list label SHALL be shown in the app language: "Mapa - Lista" in Spanish and "Mapa - Zerrenda" in
Basque, as in the legacy app. The cluster counts SHALL be plain numbers.

#### Scenario: Basque app

- **WHEN** the app language is Basque and TalkBack focuses the map/list action
- **THEN** it reads "Mapa - Zerrenda"
