# Design

> **Parked (user decision, 2026-11-24)**: the favourites feature is not defined at the product level yet, so this
> change is kept as planned but not applied. It records the legacy analysis, the server's observed fields and the
> decisions taken so far (D1–D6 and the three user answers in the proposal). Revisit the proposal with the product
> definition before `/openspec-apply-change`.

## Context

See proposal.md for the why and the user decisions. The current state that shapes the approach:

- The session account is a `StoredAccount` in Settings (`SessionCacheDS`, key `session_account`). Every field
  has a default, so a record written by an older version still decodes. It is cleared with the session (logout,
  node change, expiry). `AuthRepository.account` exposes it as a `Flow<Account?>` while a token exists.
- `LoginData.toStoredAccount` maps both the login and the legacy `shared_user_data` (`LegacyDataMigration`,
  androidMain), so one mapping change covers both.
- `AuthRepository.refreshAccount` (called at start by `NavigationViewModel`) reads the account **before** the
  request and writes `stored.withProfile(response)` after it. A write made during the request (a favourite, or
  U9's profile image) would be overwritten by that stale copy.
- What the test server sends (fixtures of 2026-11-23): the person login has `fav_entities: []`, the entity
  login has none, `GET consumer/` has `favorites: []` (shape of its items unknown), and `GET provider/` has
  none.
- Doc 06: coroutines are launched only in `viewModelScope` or inside `coroutineScope { }` in use cases. There
  is no application scope.
- The entities list (`EntitiesViewModel`, `EntitiesScreen.EntityItem`, `EntitiesFilterPanel`) applies the
  benefit and badge criteria on the device (`applyLocalFilters`) after the server's results. The applied
  `EntitiesFilter` is `@Serializable` in the `SavedStateHandle`.

## Goals / Non-Goals

**Goals:**

- One source of truth for favourites (the stored account), observed by the list through a `Flow`.
- A send path that survives leaving the screen and process death, without an application scope.
- Each piece of logic (toggle, pending, same-session, debounce, filter) testable on the JVM.

**Non-Goals:**

- A Room table or a separate Settings key for favourites.
- Generic offline write queues: this is the only pending write in the app.

## Decisions

### D1. Favourites live in `StoredAccount`

Add `favouriteIds: List<String> = emptyList()` (in tap order, no duplicates) and
`favouritesPending: Boolean = false` to `StoredAccount`. `AccountResponse` gains
`@SerialName("fav_entities") favEntities: List<String>? = null`, and `toStoredAccount` copies it for persons
and entities. That covers the person login, the entity login (absent, so empty) and the legacy migration (the
legacy `Person`/`Entity` Gson has `fav_entities`). A migrated or freshly logged-in account is not pending.
`withProfile` leaves both fields alone, and `GET consumer/`'s `favorites` is not parsed (spec "Start refresh
keeps the favourites"). `Account` gains `favouriteIds: Set<String>`.

*Alternatives*: a separate Settings key would need its own clearing on every session end. Room would break
"Room holds node content" for per-account data. Kept with the account, favourites are cleared for free, which
also gives the decision on a legacy record with no favourites (`emptyList()`).

### D2. `AuthRepository` writes are read-modify-write on the current record

- `setFavourite(entityId, favourite)` adds or removes one id (spec "A tap changes only that entity"). It sets
  `favouritesPending = true` for a person and never for an entity.
- `markFavouritesSent(sent: List<String>, whileToken)` clears `favouritesPending` only if the token is still
  `whileToken` and `favouriteIds == sent`. Otherwise it does nothing (spec "Favourites follow their own
  session").
- `refreshAccount` is fixed to apply `withProfile` to the account **as stored when the answer arrives**
  (`sessionCacheDS.getAccount()`), not to the copy read before the request. U9's `setProfileImage` already does
  this.

Each write reads and writes with no suspension point in between, so on the main dispatcher it cannot interleave
with another write.

### D3. The `favourites` feature: send path only

```mermaid
flowchart LR
  Row[EntityItem star] -->|onFavouriteClick| EVM[EntitiesViewModel]
  EVM -->|setFavourite| AR[AuthRepository]
  AR --> SC[(SessionCacheDS<br/>StoredAccount)]
  SC -->|account Flow| EVM
  SC -->|pendingFavourites Flow| NVM[NavigationViewModel]
  NVM -->|debounce 2 s| UC[SyncFavouritesUseCase]
  UC -->|PUT consumer/| FR[FavouritesRepository] --> RDS[FavouritesRemoteDS]
  UC -->|markFavouritesSent| AR
```

- `features/favourites/data/FavouritesRemoteDS.sendFavourites(ids)`: `PUT consumer/` with the body
  `FavouritesBody(@SerialName("fav_entities") ids)` through `safeRequest`. It carries the
  `// TODO(auth): ...` note of inventory 7.8 word for word.
- `FavouritesRepository.sendFavourites(ids): ApiResult<Unit>`.
- `features/favourites/domain/SyncFavouritesUseCase(authRepository, favouritesRepository)`:
  1. take the account and its token;
  2. return if the account is not a person or is not pending;
  3. send `favouriteIds`;
  4. on success, call `markFavouritesSent(ids, token)`;
  5. on failure, log with Kermit and keep the pending state. A 401 ends the session through the client, as on
     every request.
- Koin: `// --- favourites ---` with `singleOf` for the RemoteDS and the repository, and `factoryOf` or
  `singleOf` for the use case as the golden feature does.
- The toggle is a single repository call, so `EntitiesViewModel` calls `AuthRepository.setFavourite` directly
  (doc 03: use cases only when they combine or carry logic).

### D4. Debounced send in `NavigationViewModel`

`AuthRepository` exposes `pendingFavourites: Flow<PendingFavourites?>`. It is non-null only while a token
exists, the account is a person and `favouritesPending` is set, and it holds the token and the ids, with
`distinctUntilChanged`. `NavigationViewModel` collects it with `debounce(2.seconds)` in its `viewModelScope`
and calls `SyncFavouritesUseCase` on each value.

- **Start retry**: at start, a pending record emits once, so it is sent 2 s after start. There is no separate
  path.
- **After a failure**: nothing new is emitted until the next tap, as the spec requires (a tap or the next
  start).
- **Lifetime**: the navigation ViewModel lives as long as the app's root UI, so leaving the entities tab, or
  opening an entity or the profile, does not cancel a send. Process death leaves the record pending.
- `debounce` needs `@OptIn(FlowPreview::class)`.

*Alternatives*: debouncing in `EntitiesViewModel` would be cancelled when its entry is cleared. An application
`CoroutineScope` singleton breaks doc 06. WorkManager is not in the catalog and is Android-only.

### D5. Entities list: star and "Solo favoritas"

- `EntitiesFilter` gains `onlyFavourites: Boolean = false`. It is part of `isActive`, not of `isServerSide`.
  `applyLocalFilters(filter, favouriteIds)` also keeps only `id in favouriteIds` when it is set.
- `EntitiesViewModel` takes `AuthRepository` and combines `account` into the list flow. `UiState` gains
  `favouriteIds: Set<String>` and `showFavourites: Boolean` (logged in). Because the filter runs inside the
  flow, unmarking under "Solo favoritas" drops the row at once. When `account` becomes null with
  `onlyFavourites` applied, the ViewModel clears it from the applied (saved) filter.
- `onFavouriteClick(provider)` calls `authRepository.setFavourite(provider.id, provider.id !in favouriteIds)`.
- `EntityItem(isFavourite, onFavouriteClick: (() -> Unit)?)`: there is no star when the click is null. The star
  is the last element of the band, after the search marker, as in `row_entity`.
- `EntitiesFilterPanel(showOnlyFavourites)`: the `only_favs` `SwitchRow` sits above "With benefits for members"
  (legacy order). "Remove filter" clears it with the rest.

### D6. Star visuals and accessibility (doc 09)

The legacy `mipmap` `ic_star_selected` and `ic_star_unselected` are copied as density drawables. They are
tinted white with 10 dp padding, as `row_entity` draws them; task 1.2 measures them. The star is
`Modifier.toggleable(value, role = Role.Checkbox)` with `contentDescription` =
`set_entity_fav(name)`, so TalkBack also reads the state (the legacy description had no state). It has at
least a 48 dp touch target. Both fixes go in doc 09's fixes table.

## Risks / Trade-offs

- [The server may ignore `fav_entities` on `PUT consumer/`, or expect another field such as `favorites`] →
  ported as the legacy app sent it. It goes on the credential list: send, then check the next login's
  `fav_entities` and `consumer/`'s `favorites`. A wrong field only leaves a person's favourites device-local,
  as for entities.
- [Favourites changed on another device or on the web are not picked up until the next login] → accepted
  (the legacy refresh blanked them instead). Once `favorites` is understood, the refresh can adopt it when
  nothing is pending.
- [A tap less than 2 s before logout is not sent] → accepted. Logout is in the profile, two screens away, and
  the next login brings back the server's list.
- [Last write wins across devices] → accepted: the legacy app also sent the whole list.
- [A very long favourites list in Settings] → ids only, tens at most; negligible.

## Migration Plan

- No Room change. `StoredAccount`'s new fields default, so stored records decode unchanged (not pending, no
  favourites).
- The legacy migration keeps `fav_entities` through the shared mapping. No real user has run the KMP app, so
  there is nothing to backfill.
- Rollback: revert the commit. An older build ignores the unknown fields of the stored record (the Settings
  JSON decoder has `ignoreUnknownKeys`; task 2.1 checks it).
