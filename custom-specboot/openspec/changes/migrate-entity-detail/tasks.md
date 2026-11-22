# Tasks

## 0. Branch

- [x] 0.1 Create the feature branch `migrate-entity-detail` from `migrate-entities-list`, which holds U2/U3 and their archive. The project formula is `<issue>-<slug>`, but no GitHub issue exists yet: rename the branch when it does. Verify with `git branch --show-current`.
  - Created during planning (2026-11-21); `git branch --show-current` → `migrate-entity-detail`.

## 1. Read and set up

- [x] 1.1 Read the following, and note in this task any rule the design breaks (none expected):
  - `docs/architecture/README.md` and docs 02, 04, 05, 06 and 07;
  - `custom-specboot/docs/{base,frontend,backend}-standards.md` and `project-mandatory-steps.md`;
  - read-only, in the legacy app (`.../ui/entity_info/`): `EntityInfoActivity`, `EntityInfoPresenter`, `EntitiyOffersAdapter`, `ProviderSocialProfileAdapter`, `gallery/*`, the models `Entity`, `Benefit`, `SocialProfile` and `Offer`, and `res/layout/activity_entity_info.xml`.
  - No rule broken. Followed doc 04 (runtime arguments first in the ViewModel constructor) and doc 05 (`koinViewModel(parameters = { parametersOf(id) })`, as `newsEntries` does). The nodes' `toDomainSocialProfile` is private; it becomes public so entities reuse it with `SocialProfileResponse` (D2's smaller-diff option).
- [x] 1.2 Record `fixtures/ProviderDetailFixture.kt` from the live API, using `${TEST_BASE_URL}` only and never the real host. Take about 5 Madrid and Aragón entities with every detail field, trimmed: at most 3 photos each, and descriptions cut to a few HTML paragraphs. Cover the cases of design D9; mark each edited case in the file comment. Verify the fixture parses in a first `ProviderDetailsMappersTest` that fails only on the missing types.
  - Recorded `fixtures/ProviderDetailFixture.kt` (6 entities, Madrid and Aragón, every case of D9; edits listed in its comment). Two Aragón balance URLs held the instance host and were rewritten to `${TEST_BASE_URL}`; a host grep finds 0 occurrences. A personal e-mail was replaced by `seguros@example.org`. `ProviderDetailsMappersTest.fixtureParses` passes (6 entities). Live data showed a website `http://https://reasaragon.net/`, so `websiteUrl` also collapses a doubled scheme (added to 2.1).

## 2. Data: storage and domain (design D1–D3, D5)

- [x] 2.1 Write failing `EntityDetailRulesTest`, then implement `domain/EntityDetailRules.kt` (D3): `websiteUrl`, `validEmail`, `dialNumber`, `classifyBenefitLink`, `currentOffers(offers, today)`, `benefitTexts` and the location rule. Cover at least these cases:
  - `https` website, bare domain, blank and junk websites;
  - `999999999  /   9`, `+34 910 000 000` and `12`;
  - an e-mail, a URL and an invalid benefit link;
  - offers that end today, ended yesterday, are inactive, have a null end date or an unparsable one;
  - benefit texts that are identical, differ only in whitespace, are different, or are blank.

  Verify the tests pass.
  - `domain/EntityDetailRules.kt` and the domain types (`ProviderDetail.kt`). `EntityDetailRulesTest`: 14 tests, 0 failures. Two deviations from D3: the location rule follows the legacy check exactly (either coordinate 0 hides the map, not only both); `currentOffers` runs in the ViewModel, not the mapper, so `ProviderDetail.offers` holds every offer and the repository needs no clock.
- [x] 2.2 Extend the DTOs (D2): the `ProviderResponse` detail fields, `BenefitResponse`, a new `OfferResponse`, and the social profiles, either by sharing the nodes DTO or by importing it; note which here. Add `ProviderDetails` / `StoredBenefit` / `StoredOffer` / `StoredSocialProfile`, fill them in `toDbProvider()`, and add the domain `ProviderDetail`, `BenefitInfo`, `ProviderOffer` and `GeoPoint`, with `toDomainProviderDetail(categories, mediaUrl, today)`. Verify that `ProviderDetailsMappersTest` passes and covers:
  - media URLs for photos, logo, offer images and profile logos;
  - blank strings becoming null;
  - `details == null` giving `BenefitInfo.NotLoaded`.

  Also verify that the existing `ProvidersMappersTest` still passes.
  - DTO fields added (`ProviderResponse`, `BenefitResponse`, new `OfferResponse`). Social profiles reuse the nodes DTO `SocialProfileResponse` and its mapper, now public (`toDomainSocialProfile`); stored as `StoredSocialProfile`. Stored types in `data/ProviderDetails.kt`; `toProviderDetails()` and `toDomainProviderDetail(categories, mediaUrl)` in `data_mappers.kt`. `ProviderDetailsMappersTest`: 19 tests, 0 failures (media URLs, blank → null, `details == null` → `NotLoaded` with the cover as the only photo, personal fields absent from the stored JSON). `ProvidersMappersTest` 15/0 and `NodesMappersTest` 8/0 still pass.
- [x] 2.3 Add `ProviderDetailsConverter` to `database/converters.kt`, using a lenient `Json`. Unreadable JSON gives `null` and logs a warning with Kermit. Add `details` to `ProviderEntity` and bump Room to version 3 with `AutoMigration(from = 2, to = 3) // providers.details column`. Build to generate `shared/schemas/.../3.json`. Verify that `ProviderDetailsConverterTest` passes (round trip, plus unreadable JSON → null) and that `3.json` exists.
  - `ProviderDetailsConverter` (lenient `Json`; unreadable → null with a Kermit warning) registered on `AppDatabase`; `ProviderEntity.details` nullable; version 3 with `AutoMigration(from = 2, to = 3) // providers.details column`. `3.json` generated. **Trap hit:** the first build ran with the new field but still at version 2, and KSP rewrote the committed `2.json` with the new column, which would have made the 2→3 migration empty. `2.json` was restored with `git checkout`, and after a rebuild `AppDatabase_AutoMigration_2_3_Impl` runs `ALTER TABLE ProviderEntity ADD COLUMN details TEXT DEFAULT NULL`; `git diff shared/schemas/…/2.json` is empty (recorded for doc 02 in 5.1). `ProviderDetailsConverterTest`: 4 tests, 0 failures.
- [x] 2.4 Add `ProvidersDao.observeProvider(id)` and `ProvidersRepository.observeProviderDetail(id)`, which combines the DAO with the categories. Update `FakeProvidersDao`. Verify that the new `ProvidersRepositoryTest` cases pass: found, missing, and updated after a `syncProviders()` that changes the entity's benefit.
  - `ProvidersDao.observeProvider(id)` (+ `FakeProvidersDao`), `ProvidersRepository.observeProviderDetail(id)`. `ProvidersRepositoryTest`: 13 tests, 0 failures (3 new: found, missing, and followed through two syncs: benefit deactivated → `None`, entity gone → null).
- [x] 2.5 Add `Node.balanceBadgeUrl` (default `null`), mapped from `balance_badge` with the media URL (D5). Verify that a `NodesMappersTest` case passes, and that a node JSON stored without the field still decodes.
  - `Node.balanceBadgeUrl` (default null) from `balance_badge` with the media URL. `NodesFixture` gained the five live badge paths (2026-11-21). `NodesMappersTest`: 10 tests, 0 failures (new: badge resolved; a node stored by U1 without the field decodes). `syncNodes()` already rewrites the selected node when it changes, so the badge fills in on the next start (D5 holds).

## 3. MapLauncher platform service (design D4)

- [x] 3.1 Write failing `MapUrisTest`, then implement `util/MapUris.kt`. Cover:
  - `geo:` with an encoded label that has its parentheses removed;
  - OpenStreetMap, Apple Maps, Organic Maps, OsmAnd and Google Maps URLs;
  - a `.` decimal separator with negative coordinates, such as `-3.72404336929321`.

  Verify the tests pass.
  - `util/MapUris.kt`; `MapUrisTest`: 9 tests, 0 failures (geo label encoding with accents, `&` and parentheses removed; the five app URLs; negative and whole coordinates keep a `.`).
- [x] 3.2 Implement `util/MapLauncher.kt` (the interface), `AndroidMapLauncher` (`MapLauncher.android.kt`) and `IosMapLauncher` (`MapLauncher.ios.kt`, an action sheet with Apple Maps, the installed apps and cancel). Bind them in both `platformModule`s. Add the schemes `om`, `osmandmaps` and `comgooglemaps` to `LSApplicationQueriesSchemes` in `iosApp/iosApp/Info.plist`, and add `FakeMapLauncher` to `testutil`. Verify that `assembleDebug` and `compileKotlinIosSimulatorArm64` succeed. There is no Koin graph test, so the Android binding is checked at runtime in 6.5, where the map action must open.
  - `MapLauncher` (common), `AndroidMapLauncher`, `IosMapLauncher` (action sheet anchored for iPad; title reuses the legacy `entity_map_location`, plus a new `cancel` string), bound in both `platformModule`s; `FakeMapLauncher` in `testutil`. `Info.plist` `LSApplicationQueriesSchemes`: added `om`, `osmandmaps`, `comgooglemaps` and also `tel` (the phone action goes through `IosAppUriHandler`, which checks `canOpenURL`; doc 05 requires every non-web scheme listed). `assembleDebug` and `compileKotlinIosSimulatorArm64` succeed.

## 4. Presentation (design D6–D8)

- [x] 4.1 Bind `kotlin.time.Clock` (`Clock.System`) in `appModule`. Write failing `EntityDetailViewModelTest`, using `FakeMapLauncher` and a fixed clock, then implement `EntityDetailViewModel` (D6) and register it in `viewModelsModule`. Verify the tests pass. The tests cover:
  - loading → found;
  - not found;
  - the entity removed by a sync while collected;
  - the detail updated by a sync;
  - the map opened, and the fallback `OpenLink` to OpenStreetMap when `open` returns false;
  - each benefit-link result (`OpenLink`, `OpenBenefitMail`, and the `invalid_link` message);
  - `onLinkNotOpened` → `no_app_to_open_link`;
  - the badge URL from the selected node;
  - offers filtered with the fixed date.
  - `kotlin.time.Clock` bound as `Clock.System` in `appModule` (no opt-in needed with Kotlin 2.4). `features/entities/ui/detail/EntityDetailViewModel` (the `ui/detail` package, as the news detail), registered in `viewModelsModule`. `EntityDetailViewModelTest`: 12 tests, 0 failures. The loading state is checked on `state.value` before subscribing: with the unconfined test dispatcher the first stored value conflates it away.
- [x] 4.2 Move the drawer's `SocialProfiles` composable to `shared/ui/SocialProfilesRow.kt` and use it from `AppDrawer`. Verify that `assembleDebug` succeeds and the drawer still shows the node's profiles, by re-running the U1 drawer UI or manual check in 6.4.
  - `shared/ui/SocialProfilesRow.kt` (padding now passed by the caller); `AppDrawer` uses it and dropped 7 unused imports. `assembleDebug` succeeds; the drawer runtime check is in 6.5.
- [x] 4.3 Implement `EntityDetailScreen` / `EntityDetailContent` (D7), in the legacy section order, with:
  - the gallery `HorizontalPager` with arrows and an "n / total" label;
  - the HTML texts through `htmlToAnnotatedString`;
  - the contact buttons and social profiles;
  - the badge, with the fallback image copied from the legacy `mipmap-xxhdpi/img_distntivo_balance.png`;
  - the benefit, with the check and cross marks;
  - the offers, using the new `formatDate(LocalDate)` overload;
  - the "not available" state.

  Add previews for a full entity, an entity without benefit or offers, and the not-available state. Verify that `assembleDebug` succeeds and the previews render.
  - `features/entities/ui/detail/EntityDetailScreen.kt`: `EntityDetailScreen` / `EntityDetailContent` + `EntityDetailActions`, sections in the legacy order. In-text HTML links use the converter's `linkInteractionListener` and go through `tryOpenUri`, so a `mailto:` no app opens shows a message instead of throwing. Badge fallback copied as `drawable/img_default_balance_badge.png` (legacy `mipmap-xxhdpi/img_distntivo_balance.png`). `formatDate(LocalDate)` added next to the news one, with a `NewsFormattingTest` case. While doing this I found news' `toWebUrlOrNull` was the same legacy rule as `websiteUrl`: it moved to `util/WebUrls.kt` (its `WebUrlTest` too) and `websiteUrl` now only adds the doubled-scheme fix on top. Three previews (full, minimal, not available). `assembleDebug` succeeds; previews compile but were not rendered (no IDE here): the UI tests (4.7) and 6.5 cover the rendering.
- [x] 4.4 Implement `EntityGalleryScreen`: a full-screen pager that opens at `page`, with arrows and back. Verify with a preview and in 6.4.
  - `EntityGalleryScreen` in `EntityGallery.kt` (with the inline `EntityGalleryPager`): black full-screen pager opened at `page`, arrows hidden at the ends, "n / total" label, back button inside the safe-drawing insets. System back pops the entry (Navigation 3), so no extra back handler. Preview compiles; behaviour checked in 4.7 and 6.5.
- [x] 4.5 Navigation (D8):
  - change `Routes.EntityDetail` to `(id)` and add `Routes.EntityGallery(photos, page)`, both registered in `navSavedStateConfiguration`;
  - in `entitiesEntries`, replace the placeholder and add the gallery entry;
  - delete `EntityDetailPlaceholderScreen`;
  - update home's `onEntityClick`.

  Verify that `assembleDebug` succeeds and the existing navigation tests pass.
  - `Routes.EntityDetail(id)` (dropped `name`), `Routes.EntityGallery(photoUrls, page)`, both registered; `entitiesEntries` builds the detail with `parametersOf(route.id)` and the gallery entry; `EntityDetailPlaceholderScreen` deleted; home passes only the id. `assembleDebug` succeeds and all host tests pass (36 classes, 253 tests, 0 failures, `NavigationViewModelTest` included).
- [x] 4.6 Add the strings to `values/strings.xml` and `values-eu/strings.xml`, reusing the legacy texts:
  - from the legacy app: `entity_information`, `products_and_services`, `contact`, `visit_website`, `send_email_to_entity`, `dial_phone_entity`, `entity_map_location`, `balance_badge`, `distintivo_info`, `members_benefits`, `benefit_in_person`, `benefit_online`, `benefit_code_x`, `no_benefit_currently`, `benefits_not_for_intercoop`, `invalid_link`, `entity_offers`, `no_offers_right_now`, `valid_until` and `entity_logo`;
  - derived from the legacy text: `benefit_request_email_subject_no_member` (es "Solicitud de ventaja o descuento Mercado Social", eu "Merkatu Sozialeko abantaila edo deskontu eskaera");
  - new, with the Basque marked for native review in the inventory: `entities_benefits` (es "Ventajas para entidades"), `entity_not_available`, `previous_photo`, `next_photo`, `open_in_maps_title` and `cancel` (iOS sheet), unless an equivalent already exists.

  Verify that `StringResourcesTest` passes.
  - Legacy texts: all 20 listed (Basque from the legacy `values-eu`; `valid_until` in Basque drops the legacy trailing colon, "Baliozkoa %1$s arte"; Android `\"` escapes replaced by plain quotes). Derived: `benefit_request_email_subject_no_member`. New, Basque to review: `entities_benefits`, `entity_not_available`, `previous_photo`, `next_photo`, `cancel`. Instead of a new `open_in_maps_title`, the iOS sheet reuses the legacy `entity_map_location`. `StringResourcesTest` passes (in the 253).
- [x] 4.7 Write Compose UI tests on `EntityDetailContent` (D9). Verify they pass on the Android 15 emulator with `connectedAndroidDeviceTest`.
  - `composeUiTest/.../entities/ui/detail/EntityDetailContentUiTest`: 10 tests, 0 failures on the Android 15 emulator (`emulator-5556`): every section shown / left out, the "no benefit" and "no offers" texts, a single benefit text, the not-loaded benefit hidden, map / contact / badge / benefit-link callbacks, gallery arrows "1 / 3" → "3 / 3" with the arrows hidden at the ends and a tap opening page 2, the banner opening nothing.

## 5. Docs for the new patterns

- [x] 5.1 Update the docs, and verify by listing the changes in this task:
  - doc 05: a `MapLauncher` row in the platform services table, and both `platformModule` snippets;
  - doc 02: the "one JSON column for fields never queried" pattern;
  - doc 04: a route that carries its data (the gallery) and needs no ViewModel;
  - `custom-specboot/docs/data-model.md`: `ProviderDetail`, `Benefit` and `ProviderOffer`, and the "not stored" personal fields;
  - `frontend-standards.md`: the detail-from-storage pattern and the shared `SocialProfilesRow`.
  - Updated: doc 05 (`MapLauncher` row, both `platformModule` snippets, the iOS query schemes list, link builders in common code); doc 02 (the one-JSON-column pattern, and the KSP trap: bump `version` before the first build, `git diff schemas/` must touch only the new file); doc 04 (a route that carries its data and needs no ViewModel, `Routes.EntityGallery`); `data-model.md` (Node badge, `ProviderEntity.details` and the fields not stored, embedded offers, the public benefit with `BenefitInfo` / `ProviderDetail` / `ProviderOffer`); `frontend-standards.md` (detail-from-storage with `Clock`, HTML links through `linkInteractionListener`, `SocialProfilesRow`); `project-mandatory-steps.md` (the Room step now says to bump the version first and check the schema diff).

## 6. Verification

- [x] 6.1 Run `./gradlew :shared:testAndroidHostTest :androidApp:assembleDebug`, and paste the test summary here.
  - `./gradlew :shared:testAndroidHostTest :androidApp:assembleDebug` → BUILD SUCCESSFUL. Host tests: 36 classes, 253 tests, 0 skipped, 0 failures, 0 errors (189 before U4). APK built.
- [x] 6.2 With the Android 15 and 8.1 emulators running, set `ANDROID_SERIAL` to the emulator (never the phone; check `adb devices` first). Run `./gradlew :shared:connectedAndroidDeviceTest` on each, and paste the summaries here.
  - Run one emulator at a time (the laptop ran out of memory with two). Android 8.1 (`emulator-5558`, alone): the first full run had 264/265, with the U3 test `EntitiesContentUiTest.applyingAFilterShowsTheBadgeAndRemovingItClearsIt` failing (category tap lost; the class then passed 3/3 alone). The test now waits for the sheet to settle and scrolls to each row before tapping (on 8.1 the keyboard opens with the sheet). After the fix: 8.1 → 265 tests, 0 failures; Android 15 (`emulator-5556`, alone) → 265 tests, 0 failures. Both include the 10 `EntityDetailContentUiTest` tests.
- [x] 6.3 Run `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileTestKotlinIosSimulatorArm64`. State explicitly here that `iosSimulatorArm64Test`, the Xcode run and the iOS maps picker (D4) were not run, because they need a Mac. Add the picker to the Mac follow-up in `docs/plan.md`.
  - `./gradlew :shared:compileKotlinIosSimulatorArm64 :shared:compileTestKotlinIosSimulatorArm64` → BUILD SUCCESSFUL. **Not run** (need macOS / Xcode): `iosSimulatorArm64Test`, the Xcode run, and the iOS maps picker of D4 (action sheet, `canOpenURL` detection, third-party URL formats). Added to the Mac follow-up in `docs/plan.md` Next actions, item 1.
- [x] 6.4 Room upgrade on the Android 15 emulator. Build the U2/U3 app from `git archive migrate-entities-list`, install it and sync, then `installDebug` this build over it.
  - **Online:** verify `user_version` 3 and that the detail shows its full content after the sync.
  - **Offline**, by repeating the upgrade with networking off: verify that the reduced detail of D1 shows with no benefit section, and that it fills in once back online.
  - Android 15 emulator only. Version-2 app built from `git archive migrate-entities-list` (with the git-ignored `InstanceConfig.kt` and `local.properties` copied in) and Aragón synced; this build installed over it with `adb install -r`. **Online**: `user_version` 3, `ProviderEntity` has the `details` column, 61/61 entities with details after the start sync (26 news and 23 categories kept); the detail (Tranviaser) shows gallery 1/7, logo, HTML texts, contact, social profiles, the Aragón node badge, "no benefits" and "no active offers". **Offline** (repeated from a fresh version-2 install, `svc wifi/data disable` before the upgrade): the reduced detail of D1 showed, but with "no active offers right now" although the offers were not known yet. **Fixed**: `ProviderDetail.detailsLoaded` hides the benefit *and* the offers until the details are stored (UI test `detailsNotLoadedYetHideBenefitAndOffers`, mapper assertion, design D1 updated). Re-checked offline: only name, categories, map and badge. Back online and relaunched: 61/61 with details, and the detail (Planea Soluciones) shows the benefit with in person / online marks and a current offer "Válida hasta: 31/12/2026".
- [x] 6.5 Manual check on the Android 15 emulator against the live API, compared with the legacy app. Record here what was checked:
  - a Madrid entity with a benefit e-mail link (the mail app opens with the subject, or "no app" on the emulator);
  - a URL benefit link;
  - an entity without a benefit;
  - an entity with current offers;
  - an Aragón or Navarra entity with the badge (tap opens the balance page);
  - the gallery arrows and the full screen, and rotation keeping the page;
  - website, e-mail, phone and social profiles;
  - the map with no maps app (the OpenStreetMap fallback) and, if the emulator image has one, with a maps app;
  - opening from search results;
  - back keeping the list position;
  - Basque;
  - Android 8.1 insets;
  - the drawer's social profiles still working.
  - One emulator at a time, against the live API. **Android 15** (Aragón, then Madrid): badge tap opens the entity's balance page in the in-app browser, and the node badge image loads; map opens Google Maps at the coordinates with the entity name as label; with Google Maps disabled (`pm disable-user`, re-enabled after) the map opens OpenStreetMap in the in-app browser; gallery arrows 1/7 → 3/7, a tap opens full screen at 3/7, rotation keeps 3/7, back returns to the detail at 3/7; website opens in the in-app browser; e-mail and the e-mail benefit link open Gmail with a `mailto:` compose intent (the draft needs a Gmail account, so the subject itself is covered by the unit tests); phone opens the dialler; a URL benefit link (Asegurados Solidarios) opens its page; entity without benefit ("no benefits" text); entity with a current offer (Planea, "Válida hasta: 31/12/2026"); intercoop note (Biolibere); opening from search results; social profiles; back keeps the list position; the drawer's social profiles still work after the 4.2 refactor; Basque ("Entitatearen informazioa", "Bazkideentzako abantailak", offers texts; entity content stays Spanish because Madrid does not enable Basque). **Found and fixed:** two identical "Solicitar descuento" buttons in a row when the members and entities links differ. Each button now sits under its own text, and a different entities link gets the "Ventajas para entidades" heading (`membersLink` / `entitiesLink`, a new UI test, a spec scenario, design D7). **Android 8.1** (an upgrade from the U3 app, Madrid): detail and full-screen gallery insets correct. Final device runs: Android 8.1 full suite 266 tests, 0 failures, with the final code; Android 15 full suite 265/0 before the link fix, and `EntityDetailContentUiTest` 11/0 after it. Legacy app not run side by side (its behaviour was compared from the source in 1.1).
- [x] 6.6 Architecture check: `grep -rnE "^import (android|java|platform)\." shared/src/commonMain` prints nothing. Verify by pasting the (empty) output.
  - `grep -rnE "^import (android|java|platform)\." shared/src/commonMain` prints nothing (exit 1, no matches).

## 7. Wrap-up

- [x] 7.1 Update `docs/migration/inventory.md` and `docs/plan.md` (next unit: U6), and verify by listing the changes:
  - U4 ✅ with its deliberate differences: current offers only, offers not tappable until U6, the subject without the member id until U7, and the intercoop note reusing `benefits_not_for_intercoop`;
  - §6 U4 pinned;
  - §4 graph and order;
  - the Basque strings to review.
  - `docs/migration/inventory.md`: U4 ✅ with its deliberate differences (current offers only and not tappable until U6, subject without member id until U7, intercoop note reusing `benefits_not_for_intercoop`, link buttons under their texts, doubled-scheme website repaired, first phone number dialled); §4 graph U4 ✅ and order item 3 updated (next U6); §6 U4 pinned with its test classes; 7.1 records the intercoop-string decision; 7.2 records the Android verification and the pending iPhone check. §5.1 has no U4 keys. `docs/plan.md`: phase 3 status (U4 done, next U6), next action 3 (U6, then U7), new next action 5 (native Basque review list), and next action 1 (the Mac follow-up from 6.3).
- [x] 7.2 Run `/update-docs` and record its result here.
  - `/update-docs` found three gaps beyond 5.1/7.1: doc 07 (golden feature) still defined `toWebUrlOrNull` in the news domain, now a note pointing to `util/WebUrls.kt`, `mailtoUri` and `util/MapUris.kt`; doc 05's `appModule` snippet gains the `Clock` binding; `backend-standards.md` test infrastructure gains `FakeMapLauncher` and the fixed-`Clock` recipe. `base-standards.md` and `openspec-tasks-mandatory-steps.md` need nothing; the main OpenSpec specs are synced at archive.
- [x] 7.3 Run `/adversarial-review` on this change and record the verdict. Fix Blocker and Major findings before archiving.
  - Verdict **PASS WITH GAPS**, no Blocker or Major (full report in `adversarial-review.md`; same-session review). During the review, the spec scenario "Link in a description" was checked on Android 8.1 (Cyclos: tapping "El Fogón Verde" goes through the app's link handler). Open Minor findings: iOS not run; "today" for offers read when the state is built; no automated in-text link test; mail subject not seen in a mail app; the gallery tap has no click label; Android 8.1 shows the "Open with" chooser without a default browser (pre-existing U1 behaviour); legacy app not run side by side. Question: approve `room3-testing`.
- [x] 7.4 (Added after review: `room3-testing` approved by the user on 2026-11-22.) Add `androidx.room3:room3-testing` to the catalog and the device tests, write migration tests for every version, and replace the manual-upgrade rule in the docs. Verify that the tests pass on one emulator, and that they fail when a committed schema is rewritten.
  - Doc 01 catalog row; `libs.room3.testing` in `androidDeviceTest`. The Room Gradle plugin already copies `schemas/` into the device test APK's assets (`copyRoomSchemasToAndroidTestAssetsAndroidDeviceTest`), so no build change was needed. It runs on the device only: `sqlite-bundled` has no host binary in the Android host tests.
  - `AppDatabaseMigrationTest` (device, 5 tests): the latest schema is the version Room creates; every old version migrates to the latest and validates; 1→2 keeps the news; 2→3 keeps providers, categories and news with `details` null; a migrated version-2 provider is read and written through `ProvidersDao`. Android 8.1 (`emulator-5558`, the only emulator running): 5 tests, 0 failures.
  - **Finding:** with `2.json` rewritten to the version-3 entities (the trap of 3.1), these tests still passed. KSP then generated an empty `AutoMigration_2_3`, and an empty migration over a schema that already has the column is consistent. Added `SchemaHistoryTest` (host, 2 tests), which pins each committed version's `identityHash`: it fails on the rewritten `2.json` (`committedSchemasAreUnchanged`) and passes on the restored one. `2.json` restored with `git checkout` and the migrations regenerated (`AutoMigration_2_3` runs the `ALTER TABLE` again).
  - Docs: doc 02 (the two tests, the trap they catch, when a manual upgrade is still needed), `project-mandatory-steps.md` (pin the new version, run the device test), `backend-standards.md`, `architecture-improvements-proposal.md` (item done).

## Workflow follow-up

- Commit (only with explicit confirmation, no AI attribution), then archive with `/opsx:archive`, syncing
  the `entity-detail` (new) and `entities-list` specs.
- On a Mac: the iOS tests, the Xcode run and the maps picker with Organic Maps, OsmAnd and Google Maps
  installed, together with the pending Phase 0b, U1 and U2/U3 checks.
