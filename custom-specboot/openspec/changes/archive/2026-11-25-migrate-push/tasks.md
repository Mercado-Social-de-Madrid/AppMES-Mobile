# Tasks

## 0. Branch

- [x] 0.1 Create the feature branch `migrate-push` (from `migrate-app-update`, as the earlier units stack). Only
  this repo is affected. Verify with `git branch --show-current` → `migrate-push`.
  - **Done 2026-11-25.**

## 1. Preparation and legacy analysis

- [x] 1.1 Read `docs/architecture/README.md` and docs 02 (data), 03 (domain), 04 (presentation), 05 (platform
  services) and 09 (legacy UI). Start `features/push` from `07-golden-feature.md`. Legacy classes replaced, with
  their targets:
  
  - `MyFirebaseMessagingService` → `KmpNotifierPushService` + `AndroidPushSetup`;
  - `BaseActivity.processNotification` / `showNoveltyDialog` → `PushDialog` + `NavigationViewModel`;
  - `MainPresenter.onCreate` (event extras) → `MainActivity` + `PushEventsHolder`;
  - `model/Notification` → `PushMessage`;
  - `App.updateFirebaseTopicsNode/Lang`, `updateTopicsForMultilang` → `PushTopicsSync`;
  - `NoveltiesFragment` permission → `HighlightedViewModel`.
  
  Verify by listing them in the first commit's notes.
  
  - **Done 2026-11-25.** Read docs 02–05, 07, 09 and the README. The mapping above goes into the commit notes.

- [x] 1.2 Legacy UI analysis of the push dialog. Read the AppCompat `AlertDialog` theme and the strings
  `mes_news`, `new_offer(_by)`, `mes_news_message_format`, `see_full_news`, `see_full_offer`, `close`,
  `notifications_permission(_rationale_msg)`, `accept`, `cancel` in `values` / `values-eu`. Capture the legacy
  dialog on the Android 8.1 emulator with the legacy debug app:
  `adb shell am broadcast -a net.mercadosocial.moneda.action_notification_received -p net.mercadosocial.moneda.debug --es type offers --es id 1 --es title … --es message … --es proveedora …`
  The receiver is registered while an activity is resumed. Capture one news and one offer dialog. Measure the
  title, message and button sizes and the neutral button's position. Record any UX or accessibility problem:
  minor ones are fixed and recorded in doc 09, important ones go to the user. Verify by saving the captures
  under the change's evidence folder.
  
  - **Done 2026-11-25.** Strings read in `values` / `values-eu` (`strings.xml`, `strings_base.xml`). Captured on `Pixel_4_API_27` (Android 8.1) with the legacy debug app and the broadcast above: `evidence/legacy-news-dialog-api27.png`, `evidence/legacy-offer-dialog-api27.png`. Measured (2.75 px/dp): panel 213 dp high; title, bold title, message and the button row at 25 / 58 / 96 / 177 dp from the panel top; "CERRAR" at the start and "VER … COMPLETA" at the end of one row. No UX or accessibility problem found in the legacy dialog. Comparison with the new one in 10.6.

- [x] 1.3 Check the libraries against doc 01. KMPNotifier is listed. moko-permissions is approved, and the
  `-notifications` module is a new artifact of an approved library. The `com.google.gms.google-services` plugin
  is Firebase's required setup for the listed KMPNotifier, so ask the user only if they object to it as a new
  build plugin. Take the current stable versions: KMPNotifier 2.0.0, google-services 4.6.0, moko 0.20.1. Verify
  that the versions resolve from Maven Central and Google with `./gradlew :shared:dependencies` after 2.1.
  
  - **Done 2026-11-25.** KMPNotifier is in doc 01's catalog; `permissions-notifications` is a module of the approved moko-permissions; the google-services plugin is part of Firebase's setup. Versions: **KMPNotifier 2.0.2** (the split modules' current patch: `kmpnotifier` 2.0.0 is only an umbrella POM over `-core` / `-local` / `-push-firebase` 2.0.0, and 2.0.2 was published the same day, 2026-10-22; its sources were re-read), google-services 4.6.0, moko 0.20.1. `:shared:dependencies` resolves `kmpnotifier-push-firebase:2.0.2` (→ `firebase-messaging:25.0.2`) and `permissions-notifications:0.20.1`.

## 2. Build setup (Android Firebase)

- [x] 2.1 Add the following to `libs.versions.toml`, then build:
  
  - `kmpnotifier` (`kmpnotifier-push-firebase`), as `api` in `shared`'s `commonMain`;
  - `moko-permissions-notifications`, in `commonMain`;
  - the `google-services` plugin (root `apply false`, applied in `androidApp`).
  
  Verify that `./gradlew :shared:compileAndroidMain` succeeds and that `compileKotlinIosSimulatorArm64` is
  unaffected.
  
  - **Done 2026-11-25.** Catalog: `kmpnotifier-core` / `-local` / `-pushFirebase` (all three `api`, as they are exported), `moko-permissions-notifications`, plugin `googleServices`. `:shared:compileAndroidMain` and `compileKotlinIosSimulatorArm64` pass.

- [x] 2.2 Copy the legacy `~/AndroidstudioProjects/MES_Android/app/src/release/google-services.json` (project
  `app-mes`, read-only source) to `androidApp/google-services.json`. Add it to `.gitignore` next to
  `instance.properties`, with a comment. Document it in the README's instance setup: where to get it, that
  forks bring their own, and that a missing file stops the build with the plugin's message. The file comes from
  the Firebase console, so a template would hold no structure worth copying: the mandatory "template for new
  secret files" step is met by this documentation. Record that reason. Verify:
  
  - `git check-ignore androidApp/google-services.json` prints the rule;
  - `./gradlew :androidApp:assembleDebug` succeeds;
  - with the file renamed away, the build fails naming it (then restore it).
  - **Done 2026-11-25.** `git check-ignore -v` → `.gitignore:24:/androidApp/google-services.json`. `assembleDebug` passes and generates `gcm_defaultSenderId`, `google_app_id`, `google_api_key`, `project_id`. With the file moved away: "File google-services.json is missing. Searched locations: …/androidApp/google-services.json". No template, for the reason given (README, "Configuration and secrets").

- [x] 2.3 If the plugin fails on AGP 9.4.1, apply design Risk 1's fallback (a generated `resValue` task) instead,
  and record it in design.md. Verify with the same `assembleDebug` and a Firebase init at runtime (task 8.3).
  
  - **Done 2026-11-25.** Not needed: google-services 4.6.0 works with AGP 9.4.1 (2.2). Runtime init checked in 8.3.

## 3. Domain rules (characterization tests first)

- [x] 3.1 `features/push/domain/PushTopics.kt` (`pushTopics`, `cleanupTopics`) with `PushTopicsTest` (D2): `mad`
  
  + `es` → `mad_news_es` / `mad_offers_es`; an upper-case shortname lowercased; no node → empty; the cleanup for
    `mad` + `es` = `mad_news`, `mad_offers`, `mad_news_eu`, `mad_offers_eu`. Verify with
    `./gradlew :shared:testAndroidHostTest --tests '*PushTopicsTest'`.
  - **Done 2026-11-25.** `PushTopicsTest`: 4 tests pass.

- [x] 3.2 `features/push/domain/PushMessage.kt` (`PushType`, `PushTarget`, `PushMessage`, `parsePush`) with
  `PushMessageTest` (D3), using the server's real payloads from `helpers/fcm.py`. Cover:
  
  - news;
  - an offer with `proveedora`, and an offer with a blank one;
  - a data-only push with `title` / `message` in the data;
  - the notification title preferred over the data's;
  - `type=other` → null;
  - a missing or blank `id` → null;
  - non-string values (`Int`, `Boolean`) read as text.
  
  Verify with the test.
  
  - **Done 2026-11-25.** `PushMessageTest`: 9 tests pass (also a payload with no title or message anywhere). `parsePush` stays pure; `KmpNotifierPushService` logs the ignored pushes with Kermit.

## 4. Topic subscriptions

- [x] 4.1 `domain/PushService` interface. `data/PushTopicsLocalDS` (Settings: `push_subscribed_topics`,
  `push_cleanup_done`) with `PushTopicsLocalDSTest` (round trip, empty default). Verify with the test.
  
  - **Done 2026-11-25.** `PushTopicsLocalDSTest`: 3 tests pass (round trip, empty default, an unreadable value).

- [x] 4.2 `domain/PushTopicsSync` (D2: injected scope, `Mutex`, `request()`, first-run cleanup, re-subscribe once
  per process, the stored set written per successful operation). `PushTopicsSyncTest` uses a fake `PushService`
  and covers:
  
  - first run with the legacy cleanup;
  - a node change;
  - a language change;
  - the node enabling `eu` later;
  - no node → unsubscribe all;
  - an unsubscribe failure keeps the topic stored and is retried next time;
  - a cleanup failure keeps `cleanupDone` false;
  - two quick requests run one after the other;
  - a new process re-subscribes the desired topics.
  
  Verify with the test.
  
  - **Done 2026-11-25.** `PushTopicsSyncTest`: 11 tests pass. Also: a failed subscribe is not stored, and the heal of the process is retried until it succeeds. `request()` returns the `Job`, so tests join it.

- [x] 4.3 Hook `pushTopicsSync.request()` into `RefreshAllDataUseCase` right after `syncNodes`, whatever its
  result (D2). Extend `RefreshAllDataUseCaseTest`: called once per sync, also when the nodes step fails, and
  before the news step. Verify with the test.
  
  - **Done 2026-11-25.** `RefreshAllDataUseCaseTest`: 17 tests pass, 3 new ones (the reconcile right after the nodes request and before the news one; also when the nodes step fails; one reconcile per sync). `AppGraph` gets the same fake.

- [x] 4.4 `data/KmpNotifierPushService` (`PushService` + `start()` listeners, D1/D5) and
  `shared/push/PushEventsHolder` (D1). Register them in `dataModule` (`// --- push ---`). Extend the Koin check
  test, if present, so the graph resolves. Verify with `testAndroidHostTest`.
  
  - **Done 2026-11-25.** `KmpNotifierPushServiceTest` (9 tests): dialog with the UI started; a data-only push with no UI posted with its data; an Android tap (`google.sent_time`) or an iOS cold-start tap (`aps`) not handled as a received push; a tap drops a pending dialog of the same item (KMPNotifier reports taps as received pushes first on both platforms, see design D1); compare-and-clear; soft failures without KMPNotifier. `KoinGraphTest` exempts `PushTopicsSync`'s `CoroutineScope`. Full `testAndroidHostTest`: 596 tests, 0 failures.

## 5. Details fetch a missing item (specs `news`, `offers`)

- [x] 5.1 `NewsRemoteDS.getNewsItem` / `OffersRemoteDS.getOffer` (`news/{id}/`, `offers/{id}/`, trailing slash),
  the DAO `@Upsert` (no schema change: check that `git diff shared/schemas/` is empty after a build), and
  `NewsRepository.fetchNews` / `OffersRepository.fetchOffer`. Repository tests with `MockEngine` cover the path,
  the upsert visible through `observe…(id)`, a 404 → `ApiResult.Error` with nothing stored, and the node changed
  in flight → discarded. Verify with the tests.
  - **Done 2026-11-25.** `getNewsItem` / `getOffer` and `fetchNews` / `fetchOffer`. The DAOs need no new method: `BaseDao.upsert` (`@Upsert`) already exists, and `git status shared/schemas` is clean after the build. `NewsRepositoryTest` (11) and `OffersRepositoryTest` (10) pass: the path with its slash, the upsert seen through `observe…(id)`, a 404 storing nothing, a node changed in flight. The test `FakeServer` now answers `…/news/{id}/` and `…/offers/{id}/` with the fixture item, or a 404.
- [x] 5.2 `NewsDetailViewModel` / `OfferDetailViewModel`: fetch once when the first stored emission is null,
  `loading` until the fetch ends (D7). Extend their tests: found after the fetch; not found after a 404 or a
  network error; no fetch when stored; a single fetch even if the item is removed later by a sync. Update the
  Koin `viewModelOf` wiring if the constructors change. Verify with the tests.
  - **Done 2026-11-25.** A `Fetch` state (`NotStarted` / `Running` / `Done`) decided by the first stored emission; `loading = item == null && fetch != Done`. `NewsDetailViewModelTest` (10) and `OfferDetailViewModelTest` (9) pass: fetched while loading, then shown and stored; a 404; offline; no fetch when stored; no second fetch after a sync removes it. Constructors unchanged (Koin wiring as before). Full host suite: 611 tests, 0 failures.

## 6. Foreground dialog and opening from a notification

- [x] 6.1 Strings (es + eu) in `composeResources`. From the legacy app: `mes_news`, `new_offer`, `new_offer_by`,
  `see_full_news`, `see_full_offer`, `close` (`Cerrar` / `Itxi`; reuse it if an equivalent key already exists),
  `notifications_permission`, `notifications_permission_rationale_msg`. New: `channel_news_offers_name`
  ("Noticias y ofertas" / "Albisteak eta eskaintzak") and `channel_news_offers_description` (spec). Verify that
  both files have every key (a build of `generateComposeResClass`).
  - **Done 2026-11-25.** Ten keys in `values` and `values-eu` (legacy texts; `close` is new: no equivalent key existed; `accept` / `cancel` reused). Both files have the same key set (checked by script), and `generateComposeResClass` passes.
- [x] 6.2 `pushDialogTexts(message)` (D4) with `PushDialogTextsTest`: the news title; the offer title with the
  entity and without it; the button resources; the `AnnotatedString` with the bold title, a paragraph break and
  the message; a missing title or message. Verify with the test.
  - **Done 2026-11-25.** `features/push/ui/PushDialogTexts.kt`; `PushDialogTextsTest`: 5 tests pass.
- [x] 6.3 `MesAlertDialog`: an optional `neutralText` / `onNeutral` at the start of the button row (D4), with the
  other callers unchanged. A device UI test covers the neutral button's position and click. Verify by running
  that test on the phone.
  - **Done 2026-11-25.** The neutral slot went on `MesDialogPanel`, not `MesAlertDialog`: the push dialog is a back-stack entry, and doc 04 ("Dialog entries") binds those to the panel (design D4 updated). `neutralButton` is declared before `text`, so callers keep the text as a trailing lambda (declaring it last broke the member-check dialogs: 5 device failures, then fixed). The row is `SpaceBetween` (10.6). `LegacyComponentsUiTest.theDialogPanelsNeutralButtonSitsAtTheStartOfTheRow` passes on the phone. Other callers unchanged.
- [x] 6.4 `Routes.PushDialog(...)` (registered in `navSavedStateConfiguration`), `features/push/ui/navigation.kt`
  (`pushEntries(backStack)`, a dialog entry), and the `PushDialog` composable using `MesAlertDialog`, measured
  against 1.2. Verify with `PushDialogUiTest` on the phone: the texts for news and for an offer, "Ver … completa"
  replacing the dialog with the detail, "Cerrar", back.
  - **Done 2026-11-25.** `Routes.PushDialog` (+ `navSavedStateConfiguration`), `pushEntries`, `PushDialog`, `PushTarget.detailRoute()`. `PushDialogUiTest` (4 tests) passes on the phone: news and offer texts; "VER OFERTA COMPLETA" leaves `[Home, OfferDetail("42")]` (back returns home); "CERRAR" leaves `[Home]`. System back on a dialog entry is `NavDisplay`'s `onBack`, as for the member-check dialogs; the dialog itself needs a console push to appear in the real app (10.3).
- [x] 6.5 `NavigationViewModel`: collect `PushEventsHolder.foreground` → `UiAction.ShowPushDialog`, and `opened` →
  `UiAction.OpenOnTop(detail)`, or consume only when no node is selected. Each is consumed through the holder.
  `Navigation` replaces a top `PushDialog` or appends, appends the detail, and sets `holder.uiStarted` from a
  `LifecycleStartEffect`. Extend `NavigationViewModelTest`: both actions; no node → no action; a second
  foreground push while the first is shown; a consumed event not replayed when the ViewModel collects again.
  Verify with the tests.
  - **Done 2026-11-25.** `NavigationViewModel` takes `PushEventsHolder`; actions `ShowPushDialog` / `OpenOnTop`; only consumed unless the base route is `Home`. `Navigation`: replaces a top `PushDialog` or appends; appends the detail; `LifecycleStartEffect` → `onUiStarted`. `NavigationViewModelTest`: 28 tests (6 new) pass.

## 7. Notification permission

- [x] 7.1 `HighlightedViewModel.onPermissionState` (D8) with `HighlightedViewModelTest`: the four states, "Aceptar"
  → request action, "Cancelar" → closed, `onActionDone`. Verify with the test.
  - **Done 2026-11-25.** `NotificationPermission` + `onPermissionState` / `onRationaleAccepted` / `onRationaleCancelled` / `action`. `HighlightedViewModelTest`: 14 tests (4 new) pass. Full host suite: 626 tests, 0 failures.
- [x] 7.2 `HighlightedScreen`: `PermissionsController` + `BindEffect`, read the state when the tab composes,
  request on the action, and the legacy rationale `MesAlertDialog` ("Permiso de notificaciones", "Aceptar" /
  "Cancelar"). A device UI test covers the rationale dialog's texts and buttons from the state. Verify on the
  phone. The real system prompt is checked in 10.5.
  - **Done 2026-11-25.** Controller + `BindEffect`; the state read in a `LaunchedEffect` when the tab composes; the request launched in a screen scope (inside the action effect it would be cancelled when the action is cleared). `NotificationRationaleDialog` (`MesAlertDialog`). `HighlightedContentUiTest.theNotificationExplanationHasTheLegacyTextsAndButtons` passes on the phone. System prompt: 10.5.

## 8. Android platform

- [x] 8.1 `res/drawable/ic_notification.xml` in `androidApp` (a white mark on transparent, from the launcher
  icon's vector or the legacy `ic_mes_v3_green` shape). Add the manifest meta-data: the default channel
  `channel_news_offers`, the default icon, and the default colour (the legacy `colorPrimary`). Verify that the
  merged manifest has them with `./gradlew :androidApp:processDebugMainManifest`, then grep the merged file.
  - **Done 2026-11-25.** No vector of the MES mark exists (the launcher's vector foreground is still the template robot; the legacy icons are PNGs), so `ic_notification.png` is generated per density (24–96 px) as a white silhouette from the alpha of the legacy `ic_mes_v3_green` PNG, the small icon the legacy app's own notifications used. Colour `notification_color` = legacy `colorPrimary` `#B6B10A`. The merged manifest has the three `default_notification_*` meta-data, `POST_NOTIFICATIONS` (from firebase-messaging) and KMPNotifier's `MyFirebaseMessagingService`.
- [x] 8.2 `androidMain/features/push/data/AndroidPushSetup.kt` (D9): delete the legacy channel, create or update
  `channel_news_offers` with the localized texts, `KMPNotifier.initialize(... showPushNotification = false ...)`,
  `start()`, and log the token in debug. `MesApp` calls it after Koin with `R.drawable.ic_notification`.
  `MainActivity` calls `KMPNotifier.onCreateOrOnNewIntent` (D6: in `onCreate` only without a saved state, and in
  `onNewIntent`). The device test `AndroidPushSetupTest` covers: the channel exists with the Spanish name and
  `IMPORTANCE_DEFAULT`; a pre-created `channel_payments_notifs` is deleted; idempotent on a second call. Verify
  on the phone.
  - **Done 2026-11-25.** `AndroidPushSetup` (bound in the Android `platformModule`): deletes `channel_payments_notifs`, creates or updates `channel_news_offers` (`IMPORTANCE_DEFAULT`) before `KMPNotifier.initialize` (KMPNotifier would create it as `IMPORTANCE_HIGH`; an existing channel keeps its importance), then `start()` and the debug token log. `MesApp` and `MainActivity` wired as D6. `AndroidPushSetupTest` passes on the phone: 3 tests at first, then 4 with the fallback channel (10.3) and 5 with the channel refresh in the app language (11.2). On the phone the app's channel list shows `channel_news_offers` "Noticias y ofertas", importance 3.
- [x] 8.3 `LegacyDataMigration` drops the three keys (spec). Extend `LegacyDataMigrationTest` (present → removed;
  absent → no-op). Verify with the test, then `./gradlew :androidApp:installDebug` on the phone
  (`ANDROID_SERIAL`). Logcat should show the Firebase init and the debug token line, with no crash.
  - **Done 2026-11-25.** `LegacyDataMigrationTest`: 26 tests (2 new) pass. `installDebug` on the phone: logcat shows "FirebaseApp initialization successful", "Push topics: [mad_news_es, mad_offers_es] (… cleanup done: true)" and the debug FCM token line; no crash.
- [x] 8.4 Register any new platform binding in the Android `platformModule`. Verify with `assembleDebug` and the
  app starting on the phone.
  - **Done 2026-11-25.** Only `AndroidPushSetup` is new; `KoinGraphTest` passes; `assembleDebug` passes and the app starts on the phone (8.3).

## 9. iOS (compile only)

- [x] 9.1 `iosMain/features/push/data/IosPushSetup.kt` (`initPush()`, D10), plus the framework `export(...)` of the
  three KMPNotifier modules and the iOS `platformModule` bindings. Verify that `compileKotlinIosSimulatorArm64`
  and `compileTestKotlinIosSimulatorArm64` succeed on Linux. State that `iosSimulatorArm64Test`, the link and the
  Xcode run were **not** done (they need a Mac).
  - **Done 2026-11-25.** `initPush()` (`showPushNotification = false`, `askNotificationPermissionOnStart = false`, then `KmpNotifierPushService.start()` from Koin, as `handleDeepLink` does). The framework exports `kmpnotifier-core` / `-local` / `-push-firebase` (all three `api`). No new iOS `platformModule` binding: the service is common (`dataModule`). `compileKotlinIosSimulatorArm64` and `compileTestKotlinIosSimulatorArm64` pass on Linux. **Not done** (need a Mac): `iosSimulatorArm64Test`, linking the framework (it now needs the Firebase iOS SDK), the Xcode run.

## 10. Verification

- [x] 10.1 `./gradlew :shared:testAndroidHostTest` passes (paste the summary), and `./gradlew :androidApp:assembleDebug`
  succeeds.
  
  - **Done 2026-11-25.** `testAndroidHostTest`: 77 classes, **628 tests, 0 failures, 0 errors**. `assembleDebug` passes. `compileKotlinIosSimulatorArm64` and `compileTestKotlinIosSimulatorArm64` pass.

- [x] 10.2 The device tests on the phone (`ANDROID_SERIAL`, the kept test package and `am instrument`, as in the
  device-targeting notes): the new UI and setup tests plus the full suite. Report the two known U6 failures on
  this phone apart from the rest (plan item 7).
  
  - **Done 2026-11-25.** Phone (Android 11), kept test package and `am instrument`. New tests: `PushDialogUiTest` 4, `AndroidPushSetupTest` 3, `LegacyComponentsUiTest` 6, `HighlightedContentUiTest` 7: **OK (20)**. Full suite after the last change: **756 tests, 1 failure**: `LoginContentUiTest.resetDialogAsksForTheEmail`, the known flaky Compose test-framework crash ("performMeasureAndLayout called during measure layout", plan item 7; it uses `MesAlertDialog`, unchanged here). It passed in the previous full run (756/0) and in 2 of 5 isolated reruns. The two known U6 `OfferDetailContentUiTest` failures did not occur in these runs.

- [x] 10.3 Manual push checks on the phone with the user (user decision 2). I give the user the logged token. The
  user sends from the Firebase console to that token only, with custom data `event=notification`, `type`, `id`
  (and `proveedora`), using real ids of the phone's node and one id not yet synced. Then check:
  
  - a foreground news push and a foreground offer push → the dialog, then "Ver … completa" → detail;
  - background → a notification on "Noticias y ofertas" with the monochrome icon;
  - app closed → tap → the detail over home;
  - an unsynced id → loading, then the item;
  - rotation on the detail → no second detail.
  
  Record each result. Also check the topics: logcat, plus `adb shell dumpsys activity service com.google.android.gms`
  if available. Otherwise the reconcile log lines show `<sn>_news_es` / `<sn>_offers_es` and the cleanup.
  Without a send from the user, mark this task as blocked, not as done.
  - **Done 2026-11-25** with the user, Firebase console test sends to the phone's debug token (Madrid node, Spanish), on the build that also deletes FCM's fallback channel. Before the sends: the app's live channels are only `channel_news_offers` "Noticias y ofertas" (importance 3); `channel_payments_notifs` and `fcm_fallback_notification_channel` deleted (`dumpsys notification`, `mDeleted=true`); `AndroidPushSetupTest` 4/4 on the phone; topics `[mad_news_es, mad_offers_es]` with the cleanup done (reconcile log line). Results, all as expected per the user:
    - unsynced id: news 101 removed from the phone's Room database with the app stopped (`run-as`, restored by the next refresh: 64 news again afterwards); background push → notification on "Noticias y ofertas" with the white MES mark → tap → loading, then the item;
    - foreground news (101) and foreground offer (`proveedora`) → the dialog ("Noticia del MES" / "Nueva oferta de …"), "Ver … completa" → the detail, back → Home;
    - app swiped away → notification → tap → the offer over Home;
    - rotation on the detail → no second detail.
    No app crash in the crash buffer. Test-setup note: after `am force-stop` Android cancels FCM delivery to the app (`GCM: broadcast intent callback: result=CANCELLED`, `stopped=true`) until a component of it starts; normal Android behaviour, not an app bug. Not checked here: the Android 8.1 notification look and TalkBack on the dialog (plan action 3).

- [x] 10.4 Tap path without the console: `adb shell am start -n net.mercadosocial.moneda/.MainActivity --es google.message_id test --es event notification --es type offers --es id <id>`.
  Check that it opens the offer detail. Verify by a capture.
  
  - **Done 2026-11-25.** The command needs `--el google.sent_time <n>`: KMPNotifier 2.0.2 detects an FCM tap by `google.sent_time` (`Constants.KEY_ANDROID_FIREBASE_NOTIFICATION`), not `google.message_id`. On the phone: cold start → the offer detail over home, back → home (`evidence/tap-cold-offer-detail.png`, `tap-cold-back-home.png`; `tap-cold-offer-loading.png` is the first seconds of a cold start); warm tap of news 100 → its detail (`tap-warm-news-detail.png`); an offer of another node → fetched, 404 → "Esta oferta ya no está disponible" (`tap-offer-other-node-not-available.png`).

- [x] 10.5 On the `Pixel_8_Pro_API_35` emulator (allowed for Android 13+ paths; stop it afterwards): the Highlighted
  tab asks for the permission; after one denial the rationale dialog shows, and "Aceptar" asks again; after a
  permanent denial nothing is asked. Verify by captures.
  
  - **Done 2026-11-25.** `evidence/permission-1-first-visit-system-prompt-api35.png` (first visit → system prompt), `permission-2-after-one-denial-rationale-api35.png` ("Permiso de notificaciones" after one denial), `permission-3-accept-asks-again-api35.png` ("ACEPTAR" → the system asks again); after a second denial (`USER_FIXED`) the tab asks nothing. The permission flags were reset afterwards (not asked) and the emulator stopped.

- [x] 10.6 Visual comparison (doc 09): the new push dialog and the rationale dialog against the legacy captures
  from 1.2 on the Android 8.1 emulator. Also check Basque (long labels) and Android 15. Every difference is either
  fixed or recorded as a decision. Verify with side-by-side captures in the evidence folder.
  
  - **Done 2026-11-25.** Side-by-side on Android 8.1: `evidence/side-by-side-news-api27.png`, `side-by-side-offer-api27.png`. Fixed: "VER NOTICIA COMPLETA" wrapped to two lines (the app font is wider than Roboto and the row lacked about 1 dp); the row is now `SpaceBetween`, one line, at the end. Same: the panel width and height (213 dp), the title size and position, the button order and sides. Kept, the shared panel's look (every migrated dialog): the app font instead of Roboto; the bold title about 6 dp lower and the message about 4 dp lower; the button row about 19 dp higher, with 44 dp under it instead of 26 dp (Material 3 spacing). Recorded in doc 09 (11.1). Android 15 and Basque: `new-*-api35-es.png`, `new-*-api35-eu.png` (long Basque labels on one row). Rendered by a temporary capture test, deleted afterwards; the Android 8.1 notification look needs a console push (follow-up).

## 11. Docs, review and finish

- [x] 11.1 `/update-docs`:
  
  - `docs/migration/inventory.md`: the U17 row ✅ with its deliberate differences (the channel, the fetch by
    id, the cleanup, the console tests); §1 notification channel; §5.4 (the topics and the channel corrected);
    §6 U17 pinned tests; and the push-preference and §4 lines;
  - `custom-specboot/docs/data-model.md`: the push Settings keys and the dropped legacy keys;
  - `docs/plan.md`:
    - Phase 3 status (all features done but the parked U10);
    - action 1, the Mac steps from D10;
    - item 5, the new Basque strings;
    - the U17 device follow-ups (TalkBack on the dialog; the Android 8.1 notification look);
  - doc 05 if the push service pattern adds to the platform-services list;
  - doc 09: the dialog's neutral button and any fixes from 1.2.
  
  Verify by a `git diff --stat` of docs.
  
  - **Done 2026-11-25.** `git diff --stat` (U17 lines only; the other harness docs in the working tree were already modified before this change): `docs/migration/inventory.md` (U17 row ✅ with its differences, the platform rows, §4 item 13, §5.1 keys ✅, §5.4 topics and channels corrected, with the fallback-channel question for the user, §6 pinned tests); `custom-specboot/docs/data-model.md` (invariant 1 topics, invariant 4 dropped keys, new invariant 5 push Settings keys); `docs/plan.md` (Phase 3 status, the U17 Mac steps in action 1, action 3 the console checks and the channel question, item 5 Basque strings, item 7 the phone results, item 8 the dialog spacing); doc 05 (entry points, "A library with a common API"); doc 09 (`MesDialogPanel` neutral button, the push dialog). The main specs are synced at archive.

- [x] 11.2 `/adversarial-review` of the change; fix or record each finding. Verify with the review report.
  - **Done 2026-11-25.** Verdict PASS WITH GAPS (628 host tests re-run, 0 failures). Fixed:
    - **Major**, the channel texts followed the phone's language on Android 8–12. They are read in `Application.onCreate`, and below 13 AppCompat sets the in-app language as the default locale only when it creates the activity. Now `MainActivity` calls `AndroidPushSetup.refreshChannelTexts()` after `super.onCreate` (design D9). New device test `refreshingTheTextsReadsThemInTheDefaultLocale`: `AndroidPushSetupTest` OK (5) on the phone. On the `Pixel_4_API_27` emulator (Spanish system, Basque app via AppCompat's locale file): the process started alone → "Noticias y ofertas"; `MainActivity` started → "Albisteak eta eskaintzak". The app was uninstalled from the emulator afterwards and the emulator stopped.
    - **Minor**, a fetched detail could flash "not found" for a frame: the loading ended when the fetch returned, before Room re-emitted the row. `fetchNews` / `fetchOffer` now return `ApiResult<Boolean>` (stored or not), and the ViewModels end the loading once their own `state` shows the stored row (design D7). New tests `aFetchedItemIsNeverShownAsNotFoundWhileItIsStored` / `aFetchedOfferIsNeverShownAsNotAvailableWhileItIsStored` with a fake DAO whose by-id query lags (`byIdDelay`). Both failed before the fix and pass after it, 3 forced reruns. The repository tests assert `Success(true)` / `Success(false)`.
    - **Minor (tests)**: `Navigation`'s push-dialog back-stack update is now `showPushDialog` (`features/push/ui/navigation.kt`), with `ShowPushDialogTest` (3 tests).
    - **Minor (docs)**: the 8.2 note's test count.
  - Recorded as follow-ups in `docs/plan.md` action 3:
    - the single pending navigation action (a tap can replace a waiting session-expired redirect, as deep links already could);
    - a relaunch from Recents replays the notification's intent;
    - data-only pushes are tested on the JVM only.
  - After the fixes: `testAndroidHostTest` 78 classes, **633 tests, 0 failures**; `assembleDebug`, `compileKotlinIosSimulatorArm64` and `compileTestKotlinIosSimulatorArm64` pass.

## Workflow follow-up

- `/openspec-archive-change migrate-push` once 11.2 is clean (syncs `push-notifications`, `news`, `offers`).
- `/commit`, only with the user's explicit confirmation (no AI attribution, per project rules).
