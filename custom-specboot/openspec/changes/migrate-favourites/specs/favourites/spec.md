# Spec Delta

## Purpose

A logged-in member's favourite entities: marking them from the entities list, keeping them with the session, and
sending a person's favourites to the server so they follow the member's account.

## ADDED Requirements

### Requirement: Favourite star

While logged in (as a person or an entity), each entity row of the entities list (capability `entities-list`),
in the stored list and in search results, SHALL show a star: filled when the entity is a favourite, an outline
when it is not. Tapping the star SHALL mark or unmark that entity at once, without opening it. Logged out, the
rows SHALL show no star.

#### Scenario: Mark a favourite

- **WHEN** a logged-in member taps the outlined star of "Panadería La Espiga"
- **THEN** the star is filled and the entity's detail does not open

#### Scenario: Unmark a favourite

- **WHEN** a logged-in member taps the filled star of a favourite entity
- **THEN** the star becomes an outline

#### Scenario: Logged out

- **WHEN** nobody is logged in
- **THEN** the entity rows show no star

#### Scenario: Star in search results

- **WHEN** a logged-in member searches "pan" and a result is a favourite
- **THEN** that result's star is filled

### Requirement: A tap changes only that entity

Marking or unmarking an entity SHALL add or remove only that entity. Favourites that the current search or
filter hides SHALL be kept.

#### Scenario: Favourite hidden by a search

- **WHEN** "A" and "B" are favourites, the member searches a text that shows only "B" and "C", and marks "C"
- **THEN** the favourites are "A", "B" and "C"

#### Scenario: Unmark under a search

- **WHEN** "A" and "B" are favourites, a search shows only "B", and the member unmarks "B"
- **THEN** "A" is still a favourite

### Requirement: Favourites kept with the session

The favourites SHALL be stored on the device with the session's account, at once on every tap, and SHALL
survive app restarts and work offline. A person's login SHALL start from the favourites the server sends with
it; an entity's login sends none, so an entity starts with no favourites. Ending the session (logout, a node
change, expiry) SHALL remove them from the device.

#### Scenario: Restart

- **WHEN** a member marks two favourites, closes the app and opens it again
- **THEN** both entities still show a filled star

#### Scenario: Offline

- **WHEN** the device is offline and a member marks a favourite
- **THEN** its star is filled and stays filled after a restart

#### Scenario: Person's login

- **WHEN** a person logs in and the login sends the favourite ids "A" and "B"
- **THEN** "A" and "B" show a filled star

#### Scenario: Logout

- **WHEN** a member with favourites logs out and logs in again as an entity
- **THEN** no entity shows a filled star

### Requirement: Person's favourites sent to the server

A person's favourites SHALL be sent to the server as the complete list of favourite ids, about two seconds after
the last tap, so several quick taps are sent once. Until the server accepts the list, it SHALL stay pending. A
pending list SHALL be sent again when the app starts and after the next tap. A failure SHALL show no message
and SHALL never undo the member's taps. An entity's favourites SHALL never be sent.

#### Scenario: Quick taps

- **WHEN** a person marks three entities within two seconds
- **THEN** one request is sent, with the three ids among the favourites

#### Scenario: Offline tap

- **WHEN** a person marks a favourite while offline
- **THEN** the favourite is kept, nothing is shown, and the list is sent at the next app start that is online

#### Scenario: Leaving the app right after a tap

- **WHEN** a person marks a favourite and the app is closed before the list is sent
- **THEN** the list is sent at the next app start

#### Scenario: Entity's favourites

- **WHEN** an entity marks a favourite
- **THEN** no request is sent and the favourite is kept on the device

#### Scenario: Session rejected

- **WHEN** the server rejects the session's token (HTTP 401) while sending the favourites
- **THEN** the session ends as on any expired session (capability `session`)

### Requirement: Favourites follow their own session

A list sent for a session SHALL only clear the pending state of that same session, and only if the favourites
did not change while it was being sent. A send in flight when the session ends (logout, a node change, expiry,
another login) SHALL change nothing on the device.

#### Scenario: Tap during a send

- **WHEN** a person marks "C" while the list without "C" is being sent, and the server accepts it
- **THEN** the favourites stay pending and the list with "C" is sent next

#### Scenario: Logout during a send

- **WHEN** a person logs out while their list is being sent, and another account logs in before the answer
- **THEN** the new account's favourites and pending state are unchanged by the answer

### Requirement: Start refresh keeps the favourites

The account refresh when the app starts (capability `session`) SHALL NOT change the stored favourites, for a
person or an entity.

#### Scenario: Refresh after marking

- **WHEN** a person marked favourites, the server's list was not updated yet, and the app starts online
- **THEN** after the refresh the same entities show a filled star

#### Scenario: Entity's refresh

- **WHEN** an entity with favourites starts the app online
- **THEN** after the refresh its favourites are unchanged

### Requirement: Favourites kept when updating from the legacy app

A session migrated from the legacy app (capability `session`) SHALL keep the favourites the legacy app stored
with it, for a person or an entity, and they SHALL not be pending.

#### Scenario: Legacy person with favourites

- **WHEN** a person logged in to the legacy app with two favourites updates to this app
- **THEN** both entities show a filled star, and no request is sent for them at start

### Requirement: Accessible star

The star SHALL be a toggle for screen readers, described as "Marcar <entity name> como entidad favorita"
(Basque "<entity name> erakundea gogoko gisa markatu"), stating whether it is on, with a touch target of at
least 48 × 48 dp.

#### Scenario: Screen reader

- **WHEN** TalkBack focuses the filled star of "Panadería La Espiga"
- **THEN** it reads "Marcar Panadería La Espiga como entidad favorita" and that it is on
