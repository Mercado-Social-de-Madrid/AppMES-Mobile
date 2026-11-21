# Design

## Context

See proposal.md, "Why". Current state:

- **Home screen.** `HomeScreen` renders `ComingSoonTab` for `HomeTab.Entities`. Tab bodies call
  `koinViewModel()`, so their ViewModels live as long as the `Routes.Home` entry. That entry is kept
  across a node change (same-route `replaceAll`), so a tab ViewModel must reset itself when the node id
  changes, as `HomeViewModel` does.
- **Sync.** `RefreshAllDataUseCase` syncs nodes and news, records per-content failures in
  `SyncDataState.failures` keyed by `SyncedContent`, and clears news in `clearIfScopeChanged()`.
- **Room.** Room is at version 1 (`NewsEntity` only), with the schema exported under `shared/schemas/`.
  Doc 02 already describes the patterns this change needs:
  - `CategoriesRepository` joined into another repository with `combine`;
  - converters in `database/converters.kt`;
  - `replaceAll`.
- **Legacy classes replaced (read-only reference):**

  | Legacy class | What it does |
  |---|---|
  | `CategoriesInteractor`, `Category`, `CategoriesApi` | categories |
  | `EntityInteractor`, `EntitiesApi`, `FilterEntities`, `model.Entity` (list fields), `Gallery` / `Photo` | entities data |
  | `EntitiesFragment`, `EntitiesPresenter`, `EntitiesListFragment`, `EntitiesAdapter` | list UI |
  | `FilterEntitiesFragment`, `FilterEntitiesPresenter`, `CategoriesFilterAdapter` | filter UI |
  | `MainActivity`: `setFilterEntities`, `onNodeChanged`, `onMenuFilterClick`, END drawer lock | filter wiring |

- **Legacy findings that shape the specs:**
  - `categories_default.json` is `{"categories": [...], "meta": ...}`, but `getSavedCategories()` reads
    a `List<Category>` and swallows the `JsonSyntaxException`. The bundled default set was therefore
    always empty.
  - Image paths are concatenated with `MEDIA_URL`, so a missing profile image became `…/media/null` and
    then the placeholder.
  - Inactive entities were listed.
  - A filter with only switches still called the server, unfiltered and without caching.
  - Switching tabs recreated the fragment, which reshuffled the list and reset the filter.
- **Live API (2026-11-21):**
  - `categories/` is a plain list (23–40 items), with `name`, `color` and `description` localized by
    `Accept-Language`.
  - `providers/` is a plain list with no paging: 55, 62 and 215 items (about 1.1 MB).
  - `gallery.photos[].photo`, `profile_image`, `benefit.active`, `balance_url`, `is_active` and
    `latitude`/`longitude` (floats).
  - Search results add `exact_match`, `similarity` and `similarity_level`.

## Goals / Non-Goals

**Goals:**
- the list's data stored offline and joined with categories;
- deterministic, testable ordering and filtering logic in `domain/` (pure functions);
- the first Compose UI tests in the project.

**Non-goals:**
- storing the fields only the detail needs (U4 adds columns with its own migration);
- a generic "content registry" in `RefreshAllDataUseCase`. Two more explicit calls are clearer than an
  abstraction for four kinds of content.

## Decisions

### D1. Two features; code names `Category` and `Provider`

`features/categories/{data,domain}` holds `CategoriesRemoteDS`, `CategoriesDao`, `CategoryEntity`,
`CategoriesRepository` and `Category`. It has no UI, and U4–U6 reuse it.

`features/entities/{data,domain,ui}` holds the list. The user-facing name stays "entities", in the
screens, routes and strings (`EntitiesScreen`, `EntitiesViewModel`, `Routes.EntityDetail`). The data
and domain types are called **`Provider`**:
- `ProviderResponse`, `ProviderEntity`, `ProvidersDao`, `ProvidersRemoteDS`, `ProvidersRepository`,
  `Provider`. DAO names are plural, per doc 06's `<Plural>Dao` convention.

The name matches the API resource (`providers/`) and the offers payload (`provider`, U6). It also avoids
both `EntityEntity` and a clash with Room's `@Entity`. `data-model.md` asks for this decision to be
recorded once, and it is recorded there.

*Alternative*: `SocialEntity`. It is a new term found in neither the API nor the legacy code, so it was
rejected.

### D2. Storage: Room version 2, list fields only

```mermaid
erDiagram
    CategoryEntity {
        string id PK
        string name
        string color "nullable, for U5"
        int position "API order"
    }
    ProviderEntity {
        string id PK
        string name
        string categoryIds "List<String>, converter"
        string coverImage "raw path, nullable"
        bool hasActiveBenefit
        string balanceUrl "nullable"
        double latitude "nullable, for U5"
        double longitude "nullable, for U5"
    }
    ProviderEntity }o--o{ CategoryEntity : "categoryIds (joined in the repository)"
```

- **Migration.** `AppDatabase.version = 2`, with `AutoMigration(from = 1, to = 2)` and the comment
  "categories and providers tables". New tables need no spec. `StringListConverter` (JSON through
  kotlinx-serialization) goes in `database/converters.kt` with `@ColumnTypeConverters`.
- **Cover image.** `coverImage` is the first `gallery.photos[].photo` in API order, else
  `profile_image`, else `null`. Blank strings count as missing. The media-URL prefix is applied when
  mapping to the domain, as for news banners, so a change of host never needs a migration.
- **Benefit.** `hasActiveBenefit` is true when `benefit` is present and `benefit.active` is not `false`.
  A missing `active` key counts as active, which is the legacy "benefit present" rule.
- **Inactive entities.** They are dropped in the mapper before `replaceAll`, so a deactivated entity is
  deleted on the next sync. Search results are filtered the same way.
- **Category order.** `position` is the index in the API response. The DAO orders by it.

*Alternative*: a cross-reference table for categories. It needs an extra DAO and transaction for a join
that happens in memory on fewer than 300 rows, so it was rejected.

### D3. Repositories and sync

- **Categories.** `CategoriesRepository.categories: Flow<List<Category>>`, plus `syncCategories()` and
  `deleteAll()`.
- **Stored providers.** `ProvidersRepository.providers: Flow<List<Provider>>` combines
  `providersDao.observeProviders()` with `categoriesRepository.categories`, following doc 02's pattern.
  `syncProviders()` drops the response if the node changed meanwhile, as `NewsRepository` does.
- **Search.** `ProvidersRepository.search(text: String?, categoryIds: Set<String>):
  ApiResult<List<Provider>>`:
  - It calls `providers/` with `search` (trimmed) and `categories__in` (ids joined by commas). Empty
    values are omitted.
  - It maps with the current categories (`categories.first()`) and never touches Room.
  - `Provider.searchMatch` (`SearchMatch(exact, level)`) is set only when both `exact_match` and
    `similarity` are present. This is the legacy `isSearchResult()`, with `&` read as `&&`.
- **`RefreshAllDataUseCase`.**
  - `SyncedContent` gains `Categories` and `Providers`.
  - The use case calls `syncCategories()` and `syncProviders()` after news, collecting each result on its
    own, which it already does.
  - `clearIfScopeChanged()` also calls both `deleteAll()`.

### D4. Ordering and filtering are pure domain functions

The rules live in `features/entities/domain/` and are pinned by characterization tests:

- **`EntitiesFilter(text, categoryIds, withBenefits, withBadge)`**:
  - `normalized(allCategoryIds)` trims the text and turns a blank one into `null`, and treats all
    categories checked as no category filter;
  - `isServerSide` is true when there is text or a category selection;
  - `isActive` is true when any criterion is set.
- **`List<Provider>.applyLocalFilters(filter)`** keeps the providers that match the benefits and badge
  switches.
- **`List<Provider>.inSessionOrder(seed)`** sorts by `mix(seed, id)`, a 64-bit hash of the seed and the
  id.
  - The order is random per seed but stable per id. Entities added by a sync slot in, and the others keep
    their relative order (spec "Sync while the list is shown").
  - *Alternative*: `shuffled(Random(seed))`. It reorders everything when one item is added, so it was
    rejected.

```mermaid
flowchart TD
    F[applied filter] --> S{isServerSide?}
    S -- no --> R[stored providers Flow] --> L[applyLocalFilters] --> O[inSessionOrder seed] --> UI
    S -- yes --> Q[repository.search text, categories] --> L2[applyLocalFilters] --> UI2[UI, server order, markers]
```

### D5. `EntitiesViewModel` (reactive, style A)

The constructor takes `ProvidersRepository`, `CategoriesRepository`, `NodesRepository`,
`RefreshAllDataUseCase` and `SavedStateHandle`.

- **Saved state.** `seed` (a `Long`, drawn on first creation) and `filter` (JSON of `EntitiesFilter`).
  Both survive process death. A cold start creates a new ViewModel, and with it a new seed.
- **Result flow.** `filter.flatMapLatest`, with two branches:
  - **Local filter.** `combine(providers, syncStateFlow)` produces the list, `loading` when nothing is
    stored and a sync is running, and `error` from `failures[SyncedContent.Providers]` when nothing is
    stored, mirroring `NewsViewModel`.
  - **Server filter.** A `flow` emits `loading` and then the search result. A `retryTrigger`
    `MutableSharedFlow` restarts it.
- **Node change.** A collector on `selectedNode`, like the one in `HomeViewModel`, resets `filter` and
  draws a new `seed`.
- **Public API.**
  - `state: StateFlow<UiState>`, with `loading`, `entities`, `error`, `filter`, `categories` and
    `isEmpty`;
  - `onApplyFilter(filter)`, `onRemoveFilter()` and `onRetry()`. `onRetry` re-runs the sync for a local
    filter and the search for a server filter.

Dialogs (semantic-search info, marker explanation) and the panel's draft fields are screen-local
`rememberSaveable` state, because they hold no business logic.

### D6. Screen

- **Layout.** `EntitiesScreen(viewModel, onEntityClick, onMenu, contentWindowInsets)` uses `AppScaffold`
  with the "Entities" title, the menu button and a search action. The search icon sits in a `BadgedBox`
  with a dot while `filter.isActive`.
- **Filter panel.** The panel is a `ModalBottomSheet` (`skipPartiallyExpanded = true`).
  - The legacy app used an end-side drawer, and Material 3 has no end-side modal drawer. Mirroring
    `ModalNavigationDrawer` through the layout direction would break RTL and the existing start drawer, so
    that was rejected.
  - The sheet holds the `OutlinedTextField`, whose IME "Search" action applies. Next to it is the info
    icon, then the two `Switch` rows, the "Categories" header and checkbox rows. "Remove filter" and
    "Apply filters" sit at the bottom.
- **Item.** A `Card` holds an `AsyncImage` and the texts:
  - The `AsyncImage` uses the default banner as placeholder, error and fallback.
  - The texts are the name and the categories line.
  - When `searchMatch != null`, a trailing marker `IconButton` opens an `AlertDialog` with the legacy
    texts.
- **Assets.** The legacy assets `img_mes_default_banner_2.jpg`, `ic_exact_result.xml` and
  `ic_semantic_result.xml` are copied to `composeResources/drawable`.
- **Wiring.** The list is keyed by `id`, and `HomeScreen` passes `tabContentInsets`.

### D7. Detail placeholder route

`Routes.EntityDetail(id: String, name: String)` is a `@Serializable` route registered in
`navSavedStateConfiguration`. `entitiesEntries` renders a "coming soon" scaffold titled with the name,
with a back button.

`name` is carried because search results are not stored. U4 replaces the screen and may reshape the
route.

`HomeScreen` gains `onEntityClick`, and `homeEntries` pushes the route.

### D8. Legacy data

`LegacyDataMigration` removes `net.mercadosocial.moneda.shared_categories_saved` and
`net.mercadosocial.moneda.shared_entities_cache`. They are dropped caches (inventory §5.1); the second one
can be about 1 MB.

### D9. Compose UI tests

- **Dependency.** The catalog gets `compose-uiTest = org.jetbrains.compose.ui:ui-test`, with
  `version.ref = composeMultiplatform`. Doc 01 lists it as approved on 2026-11-21. Device runs may also
  need `androidx.compose.ui:ui-test-manifest`, the Android companion of the same module, for the test
  activity.
- **Placement.** `runComposeUiTest` needs an Android runtime. On `androidHostTest` that means
  Robolectric, which is not approved. A first task checks where the tests run:
  - **Preferred:** a shared test folder compiled for `androidDeviceTest` and `iosSimulatorArm64Test` but
    not for the host.
  - **Fallback:** `androidDeviceTest` only. iOS UI tests then wait for a Mac.
- The task records the outcome in doc 06.
- **Tests.**
  - the list renders names and categories;
  - the search action shows the active-filter dot after applying;
  - "Remove filter" clears it;
  - the marker dialog;
  - empty and error states.

  They use a fake ViewModel state through the stateless `EntitiesContent(state, actions)` composable, so
  no Koin is needed.

## Risks / Trade-offs

- **Search results are not stored.** Opening a search result offline is impossible; that is accepted.
  The detail placeholder gets the name from the route.
- **Sync payload.** About 1.1 MB per sync for the largest node, on every start. That is the same as the
  legacy app, and the per-content failure keeps news usable if it times out. → Ktor's default timeouts
  are kept, and the size is noted in doc 02.
- **Hash order quality.** A weak mix could cluster similar ids. → `mix` uses a SplitMix64 finalizer, and a
  test checks that two seeds give different orders on the 62-entity fixture.
- **UI tests on the host.** If `runComposeUiTest` cannot be kept off the host test run, it breaks
  `testAndroidHostTest`. → D9's first task decides the placement before any UI test is written.
- **A stored Phase 0b database at version 1.** → The `AutoMigration` adds the tables. `room3-testing`
  (`MigrationTestHelper`) is not in the catalog, so the upgrade is checked on the emulator instead: the
  version-1 build from `main` is installed, news is synced, and this build is installed over it. The
  stored news must survive and the entities must sync.

## Migration Plan

- **Delivery.** The work ships with the parity release, not on its own.
- **Rollback.** Reverting the change leaves database version 2 on testers' devices, which a version-1 build
  cannot open. Testers reinstall; there is no public user yet.
- **Data.** The legacy caches are removed on the first start after the update.
