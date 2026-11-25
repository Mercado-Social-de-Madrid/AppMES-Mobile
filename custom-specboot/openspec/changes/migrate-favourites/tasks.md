# Tasks

> **Parked (user decision, 2026-11-24)**: the favourites feature is not defined at the product level yet, so this
> change is kept as planned but not applied. It records the legacy analysis, the server's observed fields and the
> decisions taken so far (D1–D6 and the three user answers in the proposal). Revisit the proposal with the product
> definition before `/openspec-apply-change`.

## 0. Branch

- [x] 0.1 Create the feature branch `migrate-favourites` from `migrate-profile`, which holds U9 and its archive. The project formula is `<issue>-<slug>`, but no GitHub issue exists yet: rename the branch when it does. Verify with `git branch --show-current`.
  - Created during planning (2026-11-24); `git branch --show-current` → `migrate-favourites`. The user's uncommitted harness update (`custom-specboot/` 0.15.2, `.gitignore`, `README.md`, `project-standards.md`) is still in the working tree and is not part of this change.

## 1. Read and legacy analysis

- [ ] 1.1 Read the documents below. Note in this task any rule the design breaks (none expected).
  - `docs/architecture/README.md` and docs 02, 03 (when a use case is needed), 04, 05, 06 (coroutine scopes), 07 and 09.
  - `custom-specboot/docs/{base,frontend,backend}-standards.md` and `project-mandatory-steps.md`.
  - Read-only, in the legacy app (`/home/julio/AndroidstudioProjects/MES_Android/app/src/main/java/net/mercadosocial/moneda/`): `ui/entities/EntitiesPresenter` (`onPause`, `updateFavouritesLocally`, `updateFavouritesOnServer`, `processFavs`, `onEntityFavouriteClicked`), `ui/entities/list/EntitiesAdapter` and `EntitiesListFragment` (`showFavsStars`), `ui/entities/filter/FilterEntitiesFragment` and `FilterEntitiesPresenter` (`switchOnlyFavs`), `model/FilterEntities`, `model/Person.createPersonProfileFavourites`, `api/response/Data.getFav_entities`, `api/UserApi.updatePerson`, `interactor/UserInteractor.updatePerson`, `ui/main/MainPresenter.updateProfileStatus`.
  - Already read during planning (2026-11-24): all the legacy files above, `row_entity.xml`, `fragment_filter_entities.xml`, `img_star_selectable.xml`; the KMP `StoredAccount`, `AuthRepository`, `AuthRemoteDS`, `data_mappers.kt`, `Account`, `EntitiesFilter`, `EntitiesViewModel`, `EntitiesScreen.EntityItem`, `NavigationViewModel`, `AuthFixture`; the specs `entities-list` and `session`.
  - Targets: `features/favourites/{data,domain}` (new); `features/auth/{data,domain}`; `features/entities/{domain,ui}`; `shared/navigation/NavigationViewModel`; `composeResources`.
- [ ] 1.2 Legacy UI analysis (doc 09). Read `row_entity.xml`'s band again, with `ic_star_selected` and `ic_star_unselected` (mipmap densities and px sizes) and the `white` tint. Read `fragment_filter_entities.xml`'s switch block and the strings `only_favs` and `set_entity_fav` (es and eu). Capture the legacy list with stars (one filled, one outline) and the filter panel with "Solo favoritas" on the Android 8.1 emulator. Use the synthetic legacy person session planted behind the dead proxy (the U9 method, `frontend-standards.md`), with a planted `fav_entities` naming a stored entity. Measure the star's size and position in the band, and the switch rows. List the legacy problems found: the star's description has no state, and the row stays listed after unmarking under "Solo favoritas". Bring important ones to the user before section 4. Verify by listing the captures, measures and findings here.

## 2. Data and domain (D1, D2, D3)

- [ ] 2.1 Characterization first. In `AuthMappersTest`, add the cases: `LOGIN_PERSON_JSON` with `fav_entities` (add a non-empty variant to `AuthFixture`, labelled as edited from the capture) → stored `favouriteIds` in order, not pending; `LOGIN_ENTITY_JSON` → empty; `withProfile(PERSON_PROFILE_JSON)` and `withProfile(ENTITY_PROFILE_JSON)` keep `favouriteIds` and `favouritesPending`; a `StoredAccount` JSON written before U10 decodes with no favourites and not pending; a record with the new fields decodes in a decoder with `ignoreUnknownKeys` (D1 rollback). In `LegacyDataMigrationTest`, add: `LEGACY_USER_DATA_PERSON_JSON` keeps its `fav_entities` id, and an entity legacy session with `fav_entities` keeps them, both not pending. Then implement D1 (`StoredAccount` fields, `AccountResponse.favEntities`, `toStoredAccount`, `Account.favouriteIds`). Verify that both test classes pass.
- [ ] 2.2 `AuthRepository.setFavourite(entityId, favourite)`, `markFavouritesSent(sent, whileToken)`, `pendingFavourites` and the `refreshAccount` fix (D2, D4). Write the `AuthRepositoryTest` cases first:
  - mark and unmark one id; others are kept; no duplicates; a person becomes pending and an entity never does;
  - logged out → no-op;
  - `markFavouritesSent` clears pending only for the same token and the same list (another token, a changed list, no account → unchanged);
  - `pendingFavourites` emits for a pending person only, once per change, and null after logout;
  - a favourite set while `refreshAccount`'s request is in flight (inside the `MockEngine` answer) survives the refresh. Also a new profile image set meanwhile survives: the stale-copy bug.

  Verify that `AuthRepositoryTest` passes, as do the existing `ChangeProfileImageUseCaseTest` and `ProfileViewModelTest`.
- [ ] 2.3 `FavouritesRemoteDS` (`PUT consumer/`, `FavouritesBody`, the 7.8 `TODO(auth)` comment word for word), `FavouritesRepository.sendFavourites`, `SyncFavouritesUseCase`, and Koin `// --- favourites ---` (D3). Verify these `FavouritesRepositoryTest` cases (`MockEngine`):
  - `PUT` on `consumer/` with the `Authorization` header and the JSON body `{"fav_entities": [...]}` as its only key, in order, `[]` when empty;
  - an empty 2xx → `Success`; 500 → `Error`; offline → `NetworkError`.

  Verify these `SyncFavouritesUseCaseTest` cases, over the real `AuthRepository`:
  - a pending person → one request, then not pending;
  - a tap and a logout inside the mock answer → the newer state is untouched;
  - failure → still pending, no exception;
  - an entity and a non-pending person → no request;
  - logged out → no request.

  Verify that `KoinGraphTest` passes.

## 3. Presentation logic (D4, D5)

- [ ] 3.1 `NavigationViewModel`: collect `pendingFavourites` with `debounce(2.seconds)` and call `SyncFavouritesUseCase` (D4). Write the `NavigationViewModelTest` cases first, with virtual time:
  - three taps within 2 s → one request with the final list;
  - a pending record at start → sent after 2 s;
  - a failure → no retry until the next tap;
  - an entity's taps → no request;
  - logout before the delay ends → no request.

  Verify that the new and existing cases pass.
- [ ] 3.2 `EntitiesFilter.onlyFavourites`, and `applyLocalFilters(filter, favouriteIds)`. Then `EntitiesViewModel`: `AuthRepository`, `favouriteIds`, `showFavourites`, `onFavouriteClick`, and dropping `onlyFavourites` when the session ends (D5). Write the tests first.
  - `EntitiesRulesTest`: "Solo favoritas" alone, with benefits, and over search results in server order; `isActive` true and `isServerSide` false for it alone.
  - `EntitiesViewModelTest`:
    - logged out → `showFavourites` false;
    - a tap marks and unmarks, and the state follows;
    - "Solo favoritas" on the stored list, offline, in session order;
    - unmarking under it drops the row at once;
    - a hidden favourite survives a tap under a search (spec "A tap changes only that entity");
    - the session ending with "Solo favoritas" alone → unfiltered and not active, and with another criterion → that criterion kept;
    - the saved-state filter from before U10 decodes.

  Verify that both classes pass.

## 4. Screen (D5, D6)

- [ ] 4.1 Strings: copy `only_favs` and `set_entity_fav` from the legacy `strings.xml` files (es and eu) as they are. Copy the star drawables from the legacy mipmaps (the densities found in 1.2). Verify that `StringResourcesTest` passes and that `:androidApp:assembleDebug` succeeds.
- [ ] 4.2 `EntityItem(isFavourite, onFavouriteClick)`: the star last in the band, white, its measures from 1.2, `toggleable` with `Role.Checkbox`, the `set_entity_fav(name)` description and a 48 dp target. Also the `only_favs` row first among the panel's switches (`showOnlyFavourites`), the screen wiring, and previews (logged in with and without favourites, logged out, the panel with the switch). Verify that `:androidApp:assembleDebug` and `compileKotlinIosSimulatorArm64` succeed.
- [ ] 4.3 UI tests (`composeUiTest`) on Android 15, then 8.1, one emulator at a time. `EntityItem` / list tests: no star when logged out; the star is announced as a toggle with its description and state; a tap calls `onFavouriteClick` and does not open the entity. Panel test: the switch is shown only with `showOnlyFavourites` and sits above "With benefits for members"; "Remove filter" clears it. Verify by pasting each total here.
- [ ] 4.4 Doc 09: the star and the switch in the entities notes, and the fixes table rows (the star states it to screen readers; the immediate removal under "Solo favoritas"). Verify by listing the rows here.

## 5. Verification

- [ ] 5.1 Run `./gradlew :shared:testAndroidHostTest` and paste the summary. Run `./gradlew :androidApp:assembleDebug`. Run the architecture grep (`grep -rnE "^import (android|java|platform)\." shared/src/commonMain` prints nothing).
- [ ] 5.2 iOS: compile `iosSimulatorArm64` main and test. State that the iOS tests and the Xcode run were not run (they need a Mac).
- [ ] 5.3 Device tests on **one emulator at a time** (`ANDROID_SERIAL`, never the phone): `./gradlew :shared:connectedAndroidDeviceTest` on Android 8.1, then Android 15. Paste each total. Name any known flaky test (plan, item 7) that fails.
- [ ] 5.4 Manual checks on the emulators with the synthetic **person** and **entity** legacy sessions, planted offline with legacy `fav_entities`. Online steps send the fake token, so they end the session, as designed. Record the results here.
  - Check the migration: the planted favourites show filled stars, and nothing is sent at start (logcat).
  - Mark and unmark; restart; then check "Solo favoritas" alone and with a search, offline, and unmarking under it.
  - Check that a person's tap sends nothing while offline and stays pending in `session_account`, read with `run-as`.
  - Check that an entity's taps are never pending.
  - With the network back, check that the first send gets the fake token's 401 and ends the session (expected). The drawer is then logged out, with no stars and no switch.
  - Basque ("Gogokoenak bakarrik"), TalkBack on the star, Android 8.1 and 15, and the system dark mode (the app stays light).
  - A real send and its effect on the next login need valid credentials: **skip** them (user's instruction, 2026-11-23) and add them to the plan's credential list.
- [ ] 5.5 Visual comparison (doc 09) on Android 8.1: the new list rows with stars and the panel with the switch against the legacy captures of 1.2, side by side. Every difference must be a recorded fix or a user decision.

## 6. Docs, inventory and review

- [ ] 6.1 Update the docs, and verify each change by listing it here.
  - `docs/migration/inventory.md`: the U10 row (behaviour, ✅, its deliberate differences); §4 graph and order (next unit); §6 U10 pinned with its test classes (replacing "server update on pause"); U3's §6 note ("Favourites wait for U10"); 7.8 (`PUT consumer/` ported, the TODO kept); §5.1 (`shared_user_data`'s `fav_entities` now migrated).
  - `docs/plan.md`: phase 3 status and next actions. The credential list gains: a real send; whether the server accepts `fav_entities` on `PUT consumer/`; whether `consumer/`'s `favorites` mirrors it and what its items are.
  - `custom-specboot/docs/data-model.md`: the stored favourites and pending flag, `PUT consumer/`'s body, `fav_entities` no longer "U10 decides", and the refresh rule.
- [ ] 6.2 Run `/update-docs` and record what else it changed.
- [ ] 6.3 Run `/adversarial-review` on this change and record the verdict. Fix Blocker and Major findings before archiving.

## Workflow follow-up

- Commit only with explicit confirmation, with no AI attribution. Then archive with `/openspec-archive-change`, which creates the `favourites` spec and applies the `entities-list` delta.
- On a Mac: the iOS tests and the Xcode run.
- With new test credentials: a real send, the next login's `fav_entities`, and `consumer/`'s `favorites`.
