# Tasks

## 0. Branch

- [x] 0.1 Create the feature branch `migrate-entities-list` from `migrate-app-shell` (it holds U1 and its archive). The project formula is `<issue>-<slug>`, but no GitHub issue exists yet: rename the branch when it does. Verify with `git branch --show-current`.
  - Created during planning (2026-11-21); `git branch --show-current` → `migrate-entities-list`.

## 1. Read and set up

- [x] 1.1 Read `docs/architecture/README.md`, docs 02, 04, 06 and 07, `custom-specboot/docs/{base,frontend,backend}-standards.md`, `project-mandatory-steps.md`, and the legacy classes listed in design Context (read-only); verify by noting in this task any rule the design breaks (none expected).
  - One rule broken: doc 06 names DAOs in the plural (`<Plural>Dao`, `ProductsDao`), so the DAOs are `CategoriesDao` and `ProvidersDao`, not design D1's `CategoryDao` / `ProviderDao`. Nothing else conflicts.
- [x] 1.2 Add `compose-uiTest` (`org.jetbrains.compose.ui:ui-test`, `version.ref = composeMultiplatform`; check the coordinates on Maven Central) to `gradle/libs.versions.toml` and doc 01's approved catalog (approved 2026-11-21). Spike placement per design D9: one trivial `runComposeUiTest` test. Preferred: a folder compiled for device and iOS tests but not for `androidHostTest`; fallback: `androidDeviceTest`. Verify that `testAndroidHostTest` still passes, that the spike test passes on the Android 15 emulator with `connectedAndroidDeviceTest`, and that `compileTestKotlinIosSimulatorArm64` compiles. Record the chosen placement here and in doc 06.
  - Preferred placement works: `shared/src/composeUiTest/kotlin`, added with `kotlin.srcDir` to `androidDeviceTest` and `iosTest` (no extra source set, so the default hierarchy template is untouched). `androidx.compose.ui:ui-test-manifest` 1.12.1 (the Android companion) is in the catalog too. Spike `UnknownErrorViewUiTest`: `testAndroidHostTest` passes without it, it passes on the Android 15 emulator (120 device tests, 0 failures), and `compileTestKotlinIosSimulatorArm64` compiles. Recorded in doc 01 (catalog) and doc 06.
- [x] 1.3 Record live API fixtures (`TEST_HOST` only, never the real host): the categories of one node (all items), and a trimmed providers list (about 8 entities) covering:
  - gallery and no gallery;
  - no images at all;
  - active and inactive;
  - benefit and no benefit;
  - badge and no badge;
  - an unknown category id;
  - no categories.

  Also record a search response for "pan" with `exact_match` true and false. Verify the fixtures parse in a first `ProvidersMappersTest` and `CategoriesMappersTest` that fails only on the missing types.
  - `fixtures/ProvidersFixture.kt` (`PROVIDERS_JSON`: 8 Madrid entities; two are edited, as its comment says, because Madrid has no badge and no inactive benefit; `PROVIDERS_SEARCH_JSON`: 5 results for "pan", including `exact_match` false and `similarity: null`) and `fixtures/CategoriesFixture.kt` (all 24 Madrid categories). The badge URL is built from `TEST_BASE_URL`. No real unknown category id exists, so one is appended to an entity. Parsed by `ProvidersMappersTest` / `CategoriesMappersTest`.

## 2. Categories (data, U2)

- [x] 2.1 Implement `features/categories/` (design D1–D3):
  - `CategoryResponse`, `CategoriesRemoteDS`, `CategoryEntity` (with `position`), `CategoryDao` (`observeAll` ordered by `position`, `replaceAll`, `deleteAll`);
  - `CategoriesRepository`, `Category`, mappers.

  Register them in `dataModule`. Verify `CategoriesMappersTest` (API order kept, blank colour → `null`) and a `CategoriesRepositoryTest` pass: sync stores, a late response for a previous node is dropped, a failure keeps the stored rows. Also verify `KoinGraphTest` passes.
  - DAO named `CategoriesDao` (see 1.1). `CategoriesMappersTest` 3/3, `CategoriesRepositoryTest` 4/4, `KoinGraphTest` pass.

## 3. Entities data (U3)

- [x] 3.1 Implement `features/entities/data` and the `Provider` domain model (design D2–D3):
  - `ProviderResponse` (gallery, benefit, match fields), `ProviderEntity`, `ProviderDao`, `ProvidersRemoteDS` (`getProviders(nodeId, search, categoryIds)`), mappers;
  - the mappers handle the cover image, the media-URL prefix, `hasActiveBenefit`, blank → `null`, and inactive entities dropped.

  Verify `ProvidersMappersTest` passes on the fixture cases of 1.3, including `searchMatch` set only with both `exact_match` and `similarity`.
  - DAO named `ProvidersDao`. `ProvidersMappersTest` 15/15 pass.
- [x] 3.2 Room version 2: add the two entities, `AutoMigration(from = 1, to = 2)` commented "categories and providers tables", `database/converters.kt` with `StringListConverter` and `@ColumnTypeConverters`, and the DAO accessors. Verify that `./gradlew :shared:compileAndroidMain` regenerates `shared/schemas/.../2.json` and that a converter round-trip test passes.
  - `shared/schemas/.../2.json` generated (tables `CategoryEntity`, `ProviderEntity`; `categoryIds` TEXT). `StringListConverterTest` 2/2.
- [x] 3.3 Implement `ProvidersRepository`:
  - `providers` joined with categories through `combine`;
  - `syncProviders()`, dropping a late response for a previous node;
  - `search(text, categoryIds)`: parameters omitted when empty, `categories__in` comma-joined, not stored;
  - `deleteAll()`.

  Verify that `ProvidersRepositoryTest` passes with a `MockEngine` that asserts the query parameters. Cases: unknown category ids dropped from the join; search does not change the DAO; a failure is returned as `ApiResult`.
  - `ProvidersRepositoryTest` 10/10 (query parameters asserted, search leaves the DAO unchanged, categories stored later are joined too).
- [x] 3.4 Extend `RefreshAllDataUseCase`: `SyncedContent.Categories` and `SyncedContent.Providers` are synced after news, and `clearIfScopeChanged()` also clears categories and providers. Verify that `RefreshAllDataUseCaseTest` passes with new cases (all three stored, the providers failure recorded while news is still stored, a scope change clears the new tables) and that `KoinGraphTest` passes.
  - Order: nodes, news, categories, providers. `testutil/FakeServer.kt` (`respondFixture`) now serves the fixtures by path for `AppGraph` and this test. `RefreshAllDataUseCaseTest` 13/13 (new: all three stored, providers failing alone, scope change clears the new tables) and `KoinGraphTest` pass.
- [x] 3.5 Extend `LegacyDataMigration` (design D8): remove `net.mercadosocial.moneda.shared_categories_saved` and `net.mercadosocial.moneda.shared_entities_cache`. Verify a new `LegacyDataMigrationTest` case (both keys removed, other keys untouched) passes.
  - `LegacyDataMigrationTest` new case passes.

## 4. Entities domain rules

- [x] 4.1 Write failing characterization tests in `features/entities/domain`, then implement `EntitiesFilter` and the rules of design D4. Verify the tests pass. The tests cover:
  - `normalized`: blank text → `null`, all categories → none;
  - `isServerSide` and `isActive`;
  - `applyLocalFilters`: benefits, badge, both, neither;
  - `inSessionOrder`: same seed → same order; different seeds → different orders on the fixture; adding or removing one item keeps the others' relative order.
  - `EntitiesFilter.kt` (`EntitiesFilter`, `applyLocalFilters`, `inSessionOrder` with FNV-1a + SplitMix64 `orderKey`). `EntitiesRulesTest` 11/11 pass, including a check that similar ids do not cluster. The tests were written together with the code, not run red first.

## 5. Entities screen (presentation)

- [x] 5.1 Write failing `EntitiesViewModelTest`, then implement `EntitiesViewModel` (design D5) and register it in `viewModelsModule`. Verify that `EntitiesViewModelTest` and `KoinGraphTest` pass. The tests cover:
  - loading with nothing stored and a sync running; error with nothing stored after a failed providers sync; stored list in seed order;
  - a local filter needs no request, and works with the remote DS failing;
  - a server filter shows loading and then the server order, and failure → error, retry → same request;
  - remove filter → session order;
  - node change → filter cleared and a new seed;
  - filter and seed restored from `SavedStateHandle`;
  - a sync adds an entity without reordering the others.
  - `EntitiesViewModelTest` 16/16 and `KoinGraphTest` pass. Additions beyond the design: each list result carries its filter, so `UiState` never pairs a new filter with the old list. The last search result is cached for the same filter and attempt, so collecting the state again (back from a detail) does not repeat the request; applying or removing a filter clears the cache.
- [x] 5.2 Implement the UI of design D6:
  - stateless `EntitiesContent(state, actions)` with the list, the item (cover with the default-banner placeholder, name, categories, marker) and the states (loading, error with retry, empty message);
  - `EntitiesScreen` with the search action and its active-filter badge, the `ModalBottomSheet` filter panel, the semantic-search info dialog and the marker explanation dialog;
  - the legacy drawables copied to `composeResources/drawable`;
  - `@Preview`s for the list, a search result and the panel.

  Verify `./gradlew :shared:compileAndroidMain` succeeds.
  - `EntitiesScreen.kt` (`EntitiesScreen`, stateless `EntitiesContent(state, actions)`, list, item, `SearchMatchDialog`) and `EntitiesFilterPanel.kt` (`FilterPanel` bottom sheet; the draft lives in `rememberSaveable`). The list state is kept above the loading/error `when`, and a newly applied filter scrolls to the top. The legacy drawables are in `composeResources/drawable` (`img_default_banner.jpg`, and `ic_exact_result.xml` / `ic_semantic_result.xml` with literal colours instead of `@android:color`). Previews for the list, a search result, the panel and the marker dialog, using `util/preview_demo_data/entities.kt`. `:shared:compileAndroidMain` succeeds.
- [x] 5.3 Add the strings to `values/strings.xml` and `values-eu/strings.xml`, reusing the legacy texts. Verify `StringResourcesTest` passes. The strings are:
  - `search`, `with_benefits`, `with_badge`, `categories`, `apply_filters`, `remove_filter`;
  - `empty_state_text_entities`, `search_result`, `search_result_exact_match`, `search_result_similarity`, `similarity_level_*`;
  - `semantic_search`, `semantic_search_info`;
  - new content descriptions if needed. List in this task any Basque text that does not come from the legacy app.
  - All legacy texts reused; `%s` became `%1$s`; `similarity_level_unknown` ("---") is in both files because `StringResourcesTest` requires every key in both. One new string: `entity_image` (es "Imagen de la entidad", eu **"Entitatearen irudia"**, which is not from the legacy app and needs a native review). Dialogs close with the existing `back` ("Volver"/"Atzera"), as the U1 "What's new" dialog does. `StringResourcesTest` passes.
- [x] 5.4 Write Compose UI tests (placement from 1.2) on `EntitiesContent` / `EntitiesScreen` with a fake state, per design D9. Verify they pass on the Android 15 emulator. They cover:
  - names and the categories line rendered;
  - the marker dialog text;
  - the active-filter badge after applying;
  - "Remove filter" clears it;
  - the empty and error states, with retry calling the action.
  - `composeUiTest/.../EntitiesContentUiTest.kt`, 8 tests: names and categories, tap, both marker dialogs, the badge after applying (and the applied filter) then cleared by "Remove filter", the semantic-search info, the empty state, and error + retry. The badge has no visible text, so it is found by `ACTIVE_FILTER_BADGE_TAG` (doc 06 updated). They pass on the Android 15 emulator.

## 6. Navigation

- [x] 6.1 Add `Routes.EntityDetail(id, name)` and register it. Add `entitiesEntries(backStack)` with the coming-soon detail placeholder, and call it from `Navigation.kt`. `HomeScreen` renders `EntitiesScreen` for `HomeTab.Entities` (`onEntityClick`, `onMenu`, `tabContentInsets`), and `homeEntries` pushes the route. Verify that `NavigationViewModelTest`, `HomeViewModelTest` and `ArchitectureTest` (Konsist) pass.
  - `Routes.EntityDetail(id, name)` registered; `entitiesEntries` + `EntityDetailPlaceholderScreen`; `HomeScreen(onEntityClick)` renders `EntitiesScreen`. The full host suite passes (`NavigationViewModelTest`, `HomeViewModelTest`, `ArchitectureTest` included).

## 7. Verification

- [x] 7.1 Run `./gradlew :shared:testAndroidHostTest :androidApp:assembleDebug` and paste the test summary here.
  - `./gradlew :shared:testAndroidHostTest :androidApp:assembleDebug` → BUILD SUCCESSFUL; 31 classes, 189 tests, 0 failures, 0 errors.
- [x] 7.2 With the Android 15 and 8.1 emulators running (`ANDROID_SERIAL` set to the emulator, never the phone), run `./gradlew :shared:connectedAndroidDeviceTest` (UI tests included) and paste the result.
  - `ANDROID_SERIAL=emulator-5556` (Pixel_8_Pro_API_35, Android 15): 191 tests, 0 failures, 0 errors. `ANDROID_SERIAL=emulator-5558` (Pixel_4_API_27, Android 8.1.0): 191 tests, 0 failures, 0 errors. Both runs include the 9 Compose UI tests. No phone was connected.
- [x] 7.3 Run `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileTestKotlinIosSimulatorArm64`. State explicitly that `iosSimulatorArm64Test` and the Xcode run were not run because they need macOS.
  - `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileTestKotlinIosSimulatorArm64` → BUILD SUCCESSFUL (UI tests in `composeUiTest` included). `iosSimulatorArm64Test` and the Xcode run were **not run**: they need macOS.
- [x] 7.4 Room upgrade on the Android 15 emulator: install the version-1 build from `main` and sync a node's news, then `installDebug` this build over it. Verify the stored news is still shown, the entities sync, and the legacy keys are gone. Record the result here.
  - `main` holds only the first docs commit, so the version-1 build came from `migrate-app-shell` (U1, `AppDatabase.version = 1`), built from a `git archive` copy in the scratchpad. On the Android 15 emulator: installed v1, selected Madrid, news shown; added the two legacy keys plus `shared_intro_seen_3` to the legacy prefs; installed this build over it. (a) Online: database `user_version` 2, NewsEntity 60, CategoryEntity 24, ProviderEntity 211 (215 minus 4 inactive); both legacy keys removed, `shared_intro_seen_3` kept. (b) Repeated with airplane mode on before the upgrade: "Highlighted" showed the news stored by v1 (so the migration kept the rows), "Entities" showed "No hay conexión a Internet" + "Reintentar"; after turning airplane mode off, retry loaded the list.
- [x] 7.5 Manual check on the Android 15 emulator against the live API, compared with the legacy app. Record what was checked here.
  - first launch → Entities list for Madrid (images, names, categories), and a relaunch shows a different order;
  - tab round trip keeps order, scroll and filter; tap → placeholder → back;
  - search "pan" with the markers and their dialogs;
  - category filter; benefits and badge switches, also in airplane mode;
  - remove filter; search in airplane mode → error and retry;
  - node change → filter cleared;
  - node 2 (215 entities): scrolling is smooth;
  - Basque;
  - the insets on Android 8.1.
  - Against the live API, Android 15 emulator unless stated:
    - Madrid list: images, names, categories line only when known. The order differs between launches ("Sol en Papel" first after the upgrade, "dinamia s. coop. mad" after the next launch).
    - Panel: search field + info, both switches, 24 categories, buttons.
    - Search "pan" (IME search key): server order, exact-match markers, active-filter dot; the marker dialog shows the exact-match text.
    - Tab round trip: the filter and the list kept. Tap → placeholder titled "MilHojas-Ecopapelería" → back: same scroll position.
    - Remove filter: markers and dot gone, unfiltered list.
    - Airplane mode: "With benefits" alone filters the stored list; search "pan" → "No hay conexión a Internet" + "Reintentar"; back online, retry shows the results (benefits still applied).
    - Category filter "Alimentación / Bebidas": server results, no markers.
    - Node change to Navarra from the drawer: dot gone, Navarra's list, the panel lists Navarra's categories.
    - Basque (`cmd locale set-app-locales … eu`, Navarra enables eu): "Entitateak", "Bilatu", "Bazkideentzako abantailekin", "Ikurrarekin", "Kategoriak", "Iragazkia ezabatu", "Iragazkiak aplikatu"; content re-synced in Basque.
    - Android 8.1: list and top/bottom bars correctly inset; the panel sits above the 3-button bar and the keyboard. Observation: on 8.1 the search field took focus and the keyboard opened when the panel opened, which did not happen on Android 15. Minor; left as is.
    - **Not verified: smooth scrolling.** Both emulators render with SwiftShader (software GL). `gfxinfo` gives about 94% janky frames on Madrid's 211 entities and about 90% on the existing news list, so the numbers do not measure the list. Needs a check on real hardware (not the connected phone, per the session rules).
    - Not compared side by side with the legacy app on the emulator; the behaviour was compared against the legacy code (design Context).
- [x] 7.6 Architecture check: `grep -rnE "^import (android|java|platform)\." shared/src/commonMain` prints nothing. Verify by pasting the (empty) output.
  - `grep -rnE "^import (android|java|platform)\." shared/src/commonMain` printed nothing (exit 1).

## 8. Docs

- [x] 8.1 Update the docs, and verify by listing the changes:
  - `custom-specboot/docs/data-model.md`: the `Provider` naming decision, the Category row (no bundled default), the stored provider fields, and inactive entities dropped;
  - doc 02: the providers payload size, and `converters.kt` now exists;
  - doc 04: tab ViewModels reset on a node change, and the filter `ModalBottomSheet`;
  - doc 06: the UI test placement and how to run the tests.
  - `data-model.md`: the `Provider` naming decision (replaces the open note), the Entity and Category rows (stored fields, inactive dropped, payload size, no bundled default), the join rule, and invariant 4 status (both keys dropped). Doc 02: `converters.kt` / `StringListConverter`, the not-stored `search()` pattern, the payload size. Doc 04: tab ViewModels reset on a node change (the collector pattern), the filter `ModalBottomSheet` with a draft, results carrying their filter, list state above the `when`. Doc 06: Compose UI tests (placement, how to run them, test tags); doc 01: catalog row.
- [x] 8.2 Update `docs/migration/inventory.md` (U2 ✅ and U3 ✅ with the deliberate differences, §5.1 both keys ✅ dropped, §6 U3 rule status) and `docs/plan.md` (next unit). Verify by listing the changes.
  - Inventory: U2 ✅ and U3 ✅ (with the deliberate differences), §4 graph and order, §5.1 both keys ✅ dropped, §6 U3 pinned. `docs/plan.md`: phase 3 status, next U4, plus a follow-up to check scrolling on real hardware.
- [x] 8.3 Run `/update-docs` and record its result here.
  - `/update-docs` found four more files to update. `frontend-standards.md`: the Testing section (the "no UI test framework" line was no longer true), the server-vs-device filter pattern, two UI traps (SwiftShader jank, typing into Compose fields over adb). `backend-standards.md`: `respondFixture` in the test infrastructure. Doc 02: `MigrationTestHelper` needs `room3-testing`, which is not in the catalog, so migrations are checked on an emulator until it is approved. `project-mandatory-steps.md`: a Room change gets an upgrade verification task. OpenSpec main specs are synced at archive.
- [x] 8.4 Run `/adversarial-review` on this change and record the verdict; fix Blocker/Major findings before archiving.
  - Verdict **PASS WITH GAPS**: no Blocker or Major findings. The review ran in the same session as the implementation, not an independent one. Fixed during the review:
    - (Minor, code) After process death, the ViewModel's initial state had the default filter, so the screen saw a filter "change" and scrolled to the top. The initial state now carries the restored filter.
    - (Minor, artifacts) Design D1/D3 still named `CategoryDao` / `ProviderDao`; corrected to the plural names.
  Open Minor findings, left as follow-ups:
    - (tests) No UI test for the loading state, and no repository test for `search()` with no selected node (it returns an empty success).
    - (code) On Android 8.1 the panel's search field takes focus when the panel opens (7.5).
    - (verification) Scrolling smoothness not measured (software GL on the emulators, 7.5); iOS run pending a Mac.
    - (artifacts) `proposal.md` is 611 words, over the 600-word rule.
    - (Question, catalog) `room3-testing` (`MigrationTestHelper`) for migration tests: doc 02 now records the manual check until it is approved.

## Workflow follow-up

- Commit (only with explicit confirmation, no AI attribution), then archive with `/opsx:archive`, syncing
  the `entities-list`, `content-sync` and `app-shell` specs.
- iOS checks on a Mac, together with the pending Phase 0b and U1 ones (UI tests on the iOS simulator if
  1.2 placed them there).
