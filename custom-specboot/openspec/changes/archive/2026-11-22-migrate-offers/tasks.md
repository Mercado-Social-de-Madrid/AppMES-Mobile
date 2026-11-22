# Tasks

## 0. Branch

- [x] 0.1 Create the feature branch `migrate-offers` from `migrate-entity-detail`, which holds U4 and its archive. The project formula is `<issue>-<slug>`, but no GitHub issue exists yet: rename the branch when it does. Verify with `git branch --show-current`.
  - Created during planning (2026-11-22); `git branch --show-current` → `migrate-offers`.

## 1. Read and set up

- [x] 1.1 Read the following, and note in this task any rule the design breaks (none expected):
  - `docs/architecture/README.md` and docs 02, 04, 05, 06 and 07;
  - `custom-specboot/docs/{base,frontend,backend}-standards.md` and `project-mandatory-steps.md`;
  - read-only, in the legacy app: `interactor/OfferInteractor`, `api/OffersApi`, `model/Offer`, `model/Novelty`, `ui/novelties/list/*`, `ui/novelties/detail/*`, `ui/entity_info/EntityInfoPresenter.onOfferClicked`, and the layouts `row_novelty.xml` and `activity_novelty_detail.xml`.
  - Read the legacy classes listed, and the U0/U4 code that follows the docs (news list and detail, entity detail ViewModel and screen, entities and home navigation, `HomeScreen`, `di.kt`, `RefreshAllDataUseCase`). No rule broken. Two API facts found while recording 1.2 are folded into the design and specs: 3 of Madrid's 96 offers (2 current) have `title: null`, and 4 have an empty description.
- [x] 1.2 Record `fixtures/OffersFixture.kt` (`OFFERS_JSON`) from the live API (`nodes/{n}/offers/?limit=100`), using `${TEST_BASE_URL}` only and never the real host. Take about 6 Madrid and Aragón offers, with descriptions trimmed to a few HTML paragraphs. They must cover:
  - a current offer with a banner, a percentage and a price;
  - a percentage only, and a price with a `null` percentage;
  - no banner, and no end date;
  - an ended offer and an inactive one;
  - an offer whose provider is not in `PROVIDERS_JSON`.

  Label any edit as synthetic in the KDoc. Add `/offers/` to `respondFixture`. Verify that a grep of the fixtures for the instance host finds nothing, and that no personal e-mail or phone is in them.
  - `fixtures/OffersFixture.kt`: 7 offers (Madrid and Aragón, 2026-11-22), each case listed in its KDoc; only descriptions trimmed. The `Títeres Sol y Tierra` offer covers both "inactive" and "price with a null percentage". `/offers/` added to `respondFixture`. Host grep of `fixtures/`: 0; no e-mail or phone in the selection (scanned with a regex); the URLs are the entities' public websites. **Pre-existing finding**, outside this change: `testutil/TestHttp.kt` `TEST_HOST` holds the real instance host (committed in Phase 0b, `075bc6c`); reported to the user, not changed here.

## 2. Data: offers storage and sync (design D1, D3, D5, D8)

- [x] 2.1 Move `parseApiDate` and both `formatDate`s from `news/domain/NewsFormatting.kt`, and `parseOfferDate` from the entities mappers, to `util/ApiDates.kt`. Update the imports, and move their tests. Verify that `NewsFormattingTest` (or its successor) and `ProviderDetailsMappersTest` still pass.
  - `util/ApiDates.kt`: `parseApiDate`, `formatDate` (both) and `parseApiLocalDate` (the former private `parseOfferDate`, now named for what it parses). `news/domain/NewsFormatting.kt` deleted; its test moved to `util/ApiDatesTest` with a new case for dates without time. `ApiDatesTest` 5/0, `ProviderDetailsMappersTest` 19/0, `NewsMappersTest` 7/0, `NewsRepositoryTest` 7/0.
- [x] 2.2 Write failing `OfferRulesTest`, then implement `features/offers/domain/OfferRules.kt`:
  - `isCurrentOffer(active, endDate, today)`: ends tomorrow, ends today, ended yesterday, inactive, null end date;
  - `formatDiscountPercent`: `10.0` → `10%`, `7.69` → `7,69%`, `12.5` → `12,5%`, and `0.0` / `null` → none;
  - `formatPrice`: `12.5` → `12,50 €`, `90.0` → `90,00 €`, and `0.0` / `null` → none.

  Make U4's `currentOffers` delegate to `isCurrentOffer`. Verify that `OfferRulesTest` and `EntityDetailRulesTest` pass.
  - `features/offers/domain/OfferRules.kt` (`isCurrentOffer`, `formatDiscountPercent`, `formatPrice`; integer arithmetic on hundredths, so no platform number formatting); `currentOffers` delegates to `isCurrentOffer`. `OfferRulesTest` 8/0 (also `100%`, `0,99 €` and `1234,56 €` with no thousands separator), `EntityDetailRulesTest` 14/0.
- [x] 2.3 Add `OfferResponse` (the DTO, with the embedded provider) and `OffersRemoteDS.getOffers(nodeId)` with `limit=100`. Add `OfferEntity` and `OffersDao` (`observeOffers`, `observeOffer(id)`, `replaceAll`, `deleteAll`), and the mappers to the db and the domain `Offer`:
  - media URL for the banner;
  - blank text becoming null;
  - end and published dates parsed, an unreadable one becoming null.

  Write `OffersMappersTest` on `OFFERS_JSON`, covering the fixture cases of 1.2. Verify it passes.
  - `OffersRemoteDS` + `OfferResponse` / `OfferProviderResponse` (the embedded provider: id and name only); `OfferEntity` and `OffersDao` (`observeOffers` newest first, `observeOffer`, `replaceAll`, `deleteAll`); domain `Offer` (`displayTitle`, `isCurrent`, discount texts); `data_mappers.kt` (blank → null for title, description, banner, dates; media URL for the banner; dates parsed when mapping; missing `active` counts as active, as in U4). The new DTO shares the name `OfferResponse` with U4's embedded-offer DTO in `entities.data`; they are different packages and shapes, so both stay. `OffersMappersTest` 10/0.
- [x] 2.4 Register `OfferEntity` and bump `AppDatabase` to version 4 with `AutoMigration(from = 3, to = 4), // offers table`. Bump the version **before** the first build. Build, then commit `4.json` later with the change. Verify:
  - `git diff shared/schemas/` shows only the new `4.json`;
  - the generated `AppDatabase_AutoMigration_3_4_Impl` creates the table;
  - pin `4.json`'s `identityHash` in `SchemaHistoryTest`, and it passes.
  - Version 4 with `AutoMigration(from = 3, to = 4), // offers table`, `OfferEntity` registered and `offersDao()` added, all before the first build. `git status shared/schemas/` before and after the KSP build: only the new `4.json`. `AppDatabase_AutoMigration_3_4_Impl` runs `CREATE TABLE IF NOT EXISTS OfferEntity (…)`. `SchemaHistoryTest` pins `4 to 33f12567926770da02c759ac4b0abede`: 2/0.
- [x] 2.5 Implement `OffersRepository` (`offers`, `observeOffer(id)`, `syncOffers()` discarding a response for a node that is no longer selected, `deleteAll()`), and add `FakeOffersDao`. Add `SyncedContent.Offers` and the offers step in `RefreshAllDataUseCase`, after the providers. Delete the offers in `clearIfScopeChanged()`. Wire Koin (`dataModule`) and `AppGraph`. Verify that these tests pass:
  - `OffersRepositoryTest`: success, `Error`, `NetworkError`, `UnexpectedError`, a late response for a previous node, and an item removed on the server;
  - new `RefreshAllDataUseCaseTest` cases: the offers failing alone leaves the others updated, and a scope change deletes the offers;
  - `KoinGraphTest`.
  - `OffersRepository` (`offers`, `observeOffer`, `syncOffers` with the node guard, `deleteAll`), `FakeOffersDao` (no-date-last order like SQLite), `SyncedContent.Offers`, the offers step after the providers, offers deleted in `clearIfScopeChanged()`, Koin `// --- offers ---` in `dataModule`, `AppGraph.offersRepository`. `OffersRepositoryTest` 8/0 (success, `Error`, `NetworkError`, `UnexpectedError`, late response for a previous node, item removed, no node, observe one). `RefreshAllDataUseCaseTest` 14/0: new `offersFailingAloneLeaveTheRestUpdated`; the scope-change, language-change, order and overlap tests now cover the offers (the overlap test counts 10 requests). `KoinGraphTest` 1/0.

## 3. Highlighted list (design D4, D7)

- [x] 3.1 Write failing `HighlightedRulesTest`, then implement `features/highlighted/domain` (`HighlightedItem`, `mergeHighlighted(news, offers, today)`). Cover:
  - the merged order by published date, newest first;
  - expired and inactive offers dropped;
  - an item without a date listed last;
  - equal dates keeping input order.

  Verify the tests pass.
  - `features/highlighted/domain/HighlightedItem.kt`: sealed `HighlightedItem` (`NewsItem` / `OfferItem`, with a stable `key` for the lazy list) and `mergeHighlighted`. `HighlightedRulesTest` 5/0 (merge order, expired / inactive / ending-today offers, undated last, stable equal dates, empty).
- [x] 3.2 Write failing `HighlightedViewModelTest` (fixed clock), then implement `HighlightedViewModel` and register it in `viewModelsModule`. Cover:
  - loading while the first sync runs;
  - the empty state;
  - only offers;
  - an offers failure with news stored (no error);
  - nothing stored and a failed sync (error, then retry runs the sync);
  - a sync adding an offer while collected.

  Move the useful cases from `NewsViewModelTest`. Verify the tests pass.
  - `HighlightedViewModel(newsRepository, offersRepository, refreshAllData, clock)`, registered in `viewModelsModule`; `today` read from the injected `Clock` on each emission. The error is the news failure, else the offers failure, shown only when nothing is listed. `HighlightedViewModelTest` 10/0, fixed clock 2026-11-22 noon UTC. It has 5 cases moved from `NewsViewModelTest` (loading, empty, node-list failure, error and retry, stored items after a failed sync), plus merged order, only offers, offers failure with news stored, error when only the offers fail and nothing is listed, and a sync adding offers. `KoinGraphTest` 1/0. A first combined run reported BUILD FAILED from a Gradle test-worker RMI error with no failing test; each class passes on its own, and 5.1 runs the whole suite.
- [x] 3.3 Implement `HighlightedScreen` and `HighlightedContent`, with the news row moved unchanged from `NewsScreen`, an offer row (D7) and previews. Add `img_default_offer` from the legacy `mipmap-xxhdpi/ic_offer_solid.png`. Add the strings in es and eu: the legacy `offer`, `no_novelties` and `novelty_image`. Show it on `HomeTab.Highlighted`. Delete `news/ui/list` and `NewsViewModelTest`. Verify:
  - `HighlightedContentUiTest` (`src/composeUiTest`) passes for the offer row content, the default image, the empty message, and the item click callbacks;
  - `assembleDebug` succeeds;
  - no reference to `NewsScreen` or `NewsViewModel` remains outside the docs.
  - `features/highlighted/ui/HighlightedScreen.kt`: `HighlightedScreen`, stateless `HighlightedContent` (loading / error with retry / `no_novelties` / list), `HighlightedList`, the news row moved unchanged, an offer row (80 dp image with `img_default_offer` as placeholder, error and fallback; an "Oferta" label; the title, or the entity name once when there is none; "Válida hasta"), two previews; preview data `offer1` / `offerMinimal`. `img_default_offer.png` from the legacy `mipmap-xxhdpi/ic_offer_solid.png`. Legacy strings `offer`, `no_novelties`, `novelty_image` in es and eu; `news_empty` removed (unused now). `HomeTab.Highlighted` shows `HighlightedScreen`; `news/ui/list` and `NewsViewModelTest` deleted; `viewModelOf(::NewsViewModel)` removed. `grep NewsScreen|NewsViewModel` in `shared/src`: nothing (doc 07 is updated in 6.1). `assembleDebug` succeeds; `ArchitectureTest` 5/0, `StringResourcesTest` 1/0. `HighlightedContentUiTest` on Android 8.1 (`emulator-5558`, the only one running): 5/0. The first attempt ended with BUILD FAILED in 3 s before running any test; the rerun passed (the same first-run hiccup seen in U4).

## 4. Offer detail and navigation (design D2, D6)

- [x] 4.1 Move `HtmlText` from `EntityDetailScreen` to `shared/ui/HtmlText.kt`. Verify that `EntityDetailContentUiTest` still passes on the device in 5.3.
  - `shared/ui/HtmlText.kt` (public, with a `modifier`); the private copy in `EntityDetailScreen` and its three imports removed. Compiles; `EntityDetailContentUiTest` re-run on the device in 4.4.
- [x] 4.2 Write failing `OfferDetailViewModelTest`, then implement `OfferDetailViewModel` (runtime `id` first, `koinViewModel(parameters = { parametersOf(id) })`) and register it. Cover:
  - loading → found;
  - not found;
  - the offer removed by a sync while collected;
  - a link opened and not opened (message).

  Verify the tests pass.
  - `OfferDetailViewModel(id, offersRepository)` in `viewModelsModule`; `UiState(loading, offer, messages)` with `notAvailable`. **Deviation from D6**: no `UiAction`. No link needs a decision, so the description's links open from the screen (like the entity detail's contact links) and `onLinkNotOpened()` adds the message; D6 updated. `OfferDetailViewModelTest` 5/0 (loading → found, a non-current offer still opens, not found, removed while open, link not opened → message → shown). `KoinGraphTest` 1/0.
- [x] 4.3 Implement `OfferDetailScreen` and `OfferDetailContent` (D6), with previews. Add the new strings `offer_discount_x`, `offer_discounted_price_x` and `offer_not_available` in es and eu, and add them to the Basque review list. Verify that `OfferDetailContentUiTest` passes:
  - every section shown;
  - no banner;
  - each discount case of the spec;
  - "not available";
  - the entity name and banner callbacks.
  - `OfferDetailScreen` + stateless `OfferDetailBody` (loading / not available / content, so the UI test covers "not available") + `OfferDetailContent` (banner 220 dp, tappable; title or entity name; the entity as a `TextButton`; "Válida hasta"; "Descuento: …" and "Precio con descuento: …"; the description with `HtmlText`), three previews. New strings `offer_discount_x`, `offer_discounted_price_x`, `offer_not_available` in es and eu, marked as needing the Basque review. `OfferDetailContentUiTest` on Android 8.1: 7/0 (every section; no banner, title or discount; percentage only; percentage and price; no discount; not available; entity and banner taps).
- [x] 4.4 Add `Routes.OfferDetail(id)` (also in `navSavedStateConfiguration`) and an `offersEntries(backStack)` entry. Wire these taps:
  - Highlighted → offer detail;
  - offer detail → `Routes.EntityDetail(providerId)` and `Routes.EntityGallery(listOf(banner), 0)`;
  - U4's `OfferRow` → offer detail, through a new `EntityDetailActions.onOfferClick`.

  Verify that a new `EntityDetailContentUiTest` case for the offer tap passes, and that `assembleDebug` succeeds.
  - `Routes.OfferDetail(id)` (also in `navSavedStateConfiguration`), `offers/ui/navigation.kt` `offersEntries` called from `Navigation.kt`. Wired: Highlighted → offer detail (`homeEntries`); offer detail → `Routes.EntityDetail(providerId)` and `Routes.EntityGallery(listOf(banner), 0)`; U4's `OfferRow` is clickable through `EntityDetailActions.onOfferClick` / `EntityDetailScreen(onOpenOffer)`. New `EntityDetailContentUiTest.anOfferTapOpensItsDetail`: `EntityDetailContentUiTest` 12/0 on Android 8.1, which also covers the moved `HtmlText` (4.1). `assembleDebug` succeeds. A comma-separated class list for the runner ran only the first class, so each class was run on its own.

## 5. Verification

- [x] 5.1 Run `./gradlew :shared:testAndroidHostTest` and paste the summary. Run `./gradlew :androidApp:assembleDebug`. Run the architecture grep (`grep -rnE "^import (android|java|platform)\." shared/src/commonMain` prints nothing).
  - `./gradlew :shared:testAndroidHostTest`: 42 classes, 297 tests, 0 failures, 0 errors (U4 ended at 255; `NewsViewModelTest`'s 6 were replaced). `:androidApp:assembleDebug` succeeds. The architecture grep prints nothing.
- [x] 5.2 iOS: compile `iosSimulatorArm64` main and test (`./gradlew :shared:compileTestKotlinIosSimulatorArm64`). State that the iOS tests and the Xcode run were not done (they need a Mac) and add them to the Mac follow-up in `docs/plan.md`.
  - `compileKotlinIosSimulatorArm64` and `compileTestKotlinIosSimulatorArm64` succeed. The iOS tests (`iosSimulatorArm64Test`) and the Xcode run were **not** done: they need a Mac. U6's screens were added to the Mac follow-up (`docs/plan.md`, next action 1).
- [x] 5.3 Device tests on **one emulator at a time** (RAM limit): `./gradlew :shared:connectedAndroidDeviceTest` with `ANDROID_SERIAL` set to an emulator, never the phone. Run Android 8.1, then Android 15, each alone. Include `AppDatabaseMigrationTest` (3→4 needs no new test). Paste each total.
  - One emulator at a time. **Android 8.1** (`emulator-5558` alone): full suite 326 tests, 0 failures, 0 skipped, including `AppDatabaseMigrationTest` 5/0 (it covers 3→4 through `everyOldVersionMigratesToTheLatest`, no new test) and every new U6 class. Then 8.1 was stopped and **Android 15** (`emulator-5556`, Pixel 8 Pro API 35) started alone: full suite 326/0/0.
- [x] 5.4 Room upgrade, online, on one emulator: install the U4 build (version 3) from `git archive migrate-entity-detail` and sync, then install this build over it. Verify that `user_version` is 4, that the offers table is filled after the first sync, and that news, categories and entities survived.
  - Android 8.1 (`emulator-5558`, the only emulator running). The installed app was U4's build (installed 2026-11-21 during U4's checks), with a version-3 database holding Madrid (60 news, 24 categories, 211 entities), so it served as the previous build instead of a fresh `git archive` build. `installDebug` of this build over it, launched online. After 30 s: `user_version` 4; `OfferEntity` 96 rows (12 current, 3 with no title); news 60, categories 24, entities 211 unchanged.
- [x] 5.5 Manual checks against the live API (Madrid, then Aragón) on one emulator, compared with the legacy app's code. Record each:
  - the Highlighted list order and content, with no expired offers, and the offer label and default image;
  - an offer detail with a percentage and a price, one with neither, and one without a banner;
  - the banner opening full screen, and back;
  - the entity name opening the entity detail, and an offer of a provider that is not listed;
  - an offer opened from the entity detail;
  - a link in a description;
  - a node change clearing the offers;
  - the empty state on La Rioja (no offers, and check its news);
  - Basque;
  - Android 8.1 insets.
  - One emulator at a time, against the live API, driven over adb (uiautomator dumps and screenshots). **Android 8.1** (Madrid, after the 5.4 upgrade):
    - Highlighted: Jabones Mami's offer (2026-11-20) above the MESticio news item (2026-11-19), with the "Oferta" label, the entity and "Válida hasta". The whole list was scrolled and its titles compared with the merge of the stored news and current offers: the same order for the 62 comparable titles. Left out: 5 emoji titles (uiautomator encodes them differently), 3 repeated titles, 1 title the dump did not capture, and "Corio Psicología" (both an entity line and the title of an untitled offer). KUADERNOtaller's untitled offer shows its name once.
    - Offer detail: Jabones Mami ("Descuento: 10%", no price); Corio ("Descuento: 10%", "Precio con descuento: 63,00 €"); Ocio Alternativo (no image, discount or validity); amoved ("Descuento: 12,5%").
    - The banner opens full screen and back returns to the offer. The entity name opens the entity detail, and back returns to the offer. An offer tapped in the entity detail opens, and back returns to the entity.
    - A link in a description (amoved) goes through the app's handler: 8.1 shows the system "Open with" chooser (pre-existing U1 behaviour without a default browser), then a Chrome Custom Tab opens; back returns to the offer.
    - Back from an offer keeps the list position.
    - Node change: La Rioja shows the legacy empty text, and the database then holds 0 offers and 0 news. Murcia lists its one offer (no news), with the default offer image. Aragón: Planea's offer and its entity link.
    - Insets correct on the list and the detail.
    - The "offer of an entity that is not listed" case cannot be reached in the live list (both such Aragón offers ended); the unit tests and the U4 "not available" screen cover it.
  - **Android 15** (Navarra, app locale `eu` via `cmd locale set-app-locales`, reset after): "Nabarmenduak", "Eskaintza", "Baliozkoa 26/12/2030 arte", "Deskontua: 10%". The offer's own text stays Spanish (no Basque in the API, as in the legacy app).
  - **Findings, recorded for the review**: (1) the full-screen viewer describes an offer banner as "Imagen de la entidad" (U4's gallery text). (2) **Data**: Planea's title says "10% descuento" but its `discount_percent` is 50, so the app shows "Descuento: 50%". The legacy app never showed the field, so the mismatch did not surface there.

## 6. Docs, inventory and review

- [x] 6.1 Update the docs, and verify each change by listing it here:
  - `docs/migration/inventory.md`: U6 ✅ with its deliberate differences (current offers only; the discount shown; the notification permission moved to U17); §4 graph and order (next unit); §6 U6 pinned with its test classes;
  - `docs/plan.md`: phase status, next action, the Mac follow-up, and the Basque review list;
  - `custom-specboot/docs/data-model.md` (`Offer`, `OfferEntity`);
  - doc 07: the note that the news list now lives in `highlighted` (D4);
  - doc 02 or doc 05 only if a pattern changed.
  - `docs/migration/inventory.md`: U6 row ✅ with its deliberate differences (current offers only; the discount shown; a missing title shows the entity's name; the notification permission and `offers/{id}` move to U17); §3 permissions row (U6 no longer asks); §4 graph U6 ✅ and order item 4 (next U7; U17 gains the permission and open-by-id); §6 U6 pinned with its test classes. `docs/plan.md`: phase 3 status (U6 done, next U7), next action 3 (U7), next action 5 (U6's three Basque strings), and next action 1 (U6 in the Mac follow-up, from 5.2). `custom-specboot/docs/data-model.md`: the Offer row (`OfferEntity`, what is not stored, current decided on read), the live-API notes on offers (null titles, empty texts, discount values that contradict the text), and the provider-on-offer rule. Doc 07: a note that the news list now lives in `features/highlighted/` and the date helpers in `util/ApiDates.kt`. Docs 02 and 05 need no change (the offers table follows the existing patterns; no new platform service).
- [x] 6.2 Run `/update-docs` and record what else it changed.
  - `/update-docs` found two more files. `frontend-standards.md`: the merged-list rule (loading and error apply to what is listed; the failure of any merged content; pattern `HighlightedViewModel` with a pure `mergeHighlighted`), the stateless `XBody` for loading / not available / content (pattern `OfferDetailBody`), `shared/ui/HtmlText`, and the stale `NewsViewModel` pattern replaced. `backend-standards.md`: the four steps for a new synced resource (`SyncedContent`, a `RefreshAllDataUseCase` step, `clearIfScopeChanged`, `respondFixture`) and "store what the API returns, decide date rules on read". No other doc names the deleted news list. `base-standards.md` and `openspec-tasks-mandatory-steps.md` need nothing; the main OpenSpec specs are synced at archive.
- [x] 6.3 Run `/adversarial-review` on this change and record the verdict. Fix Blocker and Major findings before archiving.
  - Verdict **PASS WITH GAPS**, no Blocker or Major (full report in `adversarial-review.md`; same-session review). Questions for the user: (1) the API's discount fields can contradict the offer's text (Planea: "10% descuento", `discount_percent` 50, shown as "Descuento: 50%"); (2) the pre-existing `TEST_HOST` holding the real host (Phase 0b). **Decision (2026-11-22)**: keep the discount fields; wrong values are data for the node. `TEST_HOST` left for a separate change. Minor: iOS not run; the full-screen viewer's "Imagen de la entidad" text and missing click labels; embedded vs stored offers can diverge when one request fails (accepted, D2); "today" read per emission; no automated in-text link test; first device run after start fails before tests; two `OfferResponse` DTOs.

## Workflow follow-up

- Commit (only with explicit confirmation, no AI attribution), then archive with `/opsx:archive`. The archive syncs the new `offers` and `highlighted` specs and the `news`, `app-shell`, `content-sync` and `entity-detail` deltas.
- On a Mac: the iOS tests and the Xcode run, together with the pending checks of earlier units.
