# Tasks

## 0. Branch

- [x] 0.1 Create the feature branch `migrate-app-update` from `migrate-language-picker`, which holds U16 and its archive (`31f9a35`). The project formula is `<issue>-<slug>`, but no GitHub issue exists yet: rename the branch when one is opened. The harness files already modified in the working tree are not part of this change: leave them out of its commit. Verify with `git branch --show-current`.

## 1. Read and legacy analysis

- [x] 1.1 Read the documents below, and note in this task any rule the design breaks (none expected). Verify by listing what was read here.
  - `docs/architecture/README.md`, docs 02 (RemoteDS, Settings), 04 (ViewModel), 05 (platform services, `platformModule`), 06 (tests) and 09 (legacy UI).
  - `docs/architecture/07-golden-feature.md` (the new feature starts from a copy).
  - `custom-specboot/docs/{base,backend,frontend}-standards.md` and `project-mandatory-steps.md`.
  - Legacy, read-only: `App.java` (the `SimpleAppUpdate` lines), `res/layout/activity_main.xml`, and the AAR `com.triskelapps:simpleappupdate:0.1.4` (layout `view_update_app`, strings, `SimpleAppUpdate`, `SimpleAppUpdateView`, `CheckAppUpdateWorker`). All of these were already read during planning (2026-11-24) and are summarised in design Context.
  - Festiverso, read-only: `util/app_update_checker/*` and `MainActivity`.
  - **Done 2026-11-25.** Read: architecture README, doc 02 (RemoteDS, Settings), 04 (ViewModel state), 05, 06, 09,
    07 (layout), backend standards (platform services, testing), frontend standards (UI traps),
    `project-mandatory-steps.md`; Festiverso's three `app_update_checker` files; the AAR's `view_update_app` and
    `ic_close` (24 dp vector), and `activity_main.xml`'s `SimpleAppUpdateView` (green_light, black, `TextBase.Purple`).
    Existing code read: `di.kt`, both `platformModule`s, `MesApp`, `MainActivity`, `HomeScreen`/`HomeLayout`,
    `home/ui/navigation.kt`, `ApiWrapper.kt`, `OnboardingLocalDS`, the test utilities, `KoinGraphTest`,
    `HomeLayoutUiTest`. Rules the design breaks: none. One wording difference to record in doc 05 (7.1): doc 05 says an
    activity holder "is set from `MainActivity`"; D5 registers it as lifecycle callbacks from `MesApp`, which also
    covers any later activity. The iOS plain client is built inside the RemoteDS's binding (no second `HttpClient`
    binding, so no qualifier is needed).
- [x] 1.2 Legacy UI analysis. Map the legacy banner to doc 09's tokens: `GreenLight`, `Purple`, SinkinSans 13 sp, the 5/10 dp paddings, the bold caps button and the black close icon. Then list the deviations: the 48 dp targets, the Basque texts, the polite live region and the close label. The legacy banner cannot be shown live, because it needs a Play update (design Risks). If the legacy debug app on the phone happens to show it, capture it. Bring any important legacy UX problem to the user before section 4. Verify by recording the mapping and the deviation list here.
  - **Done 2026-11-25.** Mapping (AAR `view_update_app` + `activity_main` attributes):

    | Legacy | Value | Compose |
    |---|---|---|
    | `app:backgroundColor="@color/green_light"` | `#DAD40C` | `MesColors.GreenLight` background |
    | `app:textStyle="@style/TextBase.Purple"` | SinkinSans 13 sp, +5 dp line spacing, `#5A366C` | `bodyMedium` (13 sp, 18 sp line, `Trim.None`), `MesColors.Purple` |
    | message `layout_weight="1"` | free width, wraps | `Modifier.weight(1f)` |
    | row padding | 5 dp sides, 10 dp top/bottom | 5 dp start; vertical see deviation 1 |
    | button `textAllCaps`, `textStyle="bold"`, no size | system font 14 sp bold black, 5 dp padding, 15 dp end margin | `FontFamily.Default` 14 sp bold `Black`, 5 dp padding, `uppercase()` |
    | `ic_close`, `app:tint="#000"`, 3 dp padding | 24 dp vector | `Icons.Default.Close` 24 dp, `Black` |
    | `background_pressed_common` | press highlight | ripple |

    Legacy row height: 10 + 30 (close icon 24 + 2 × 3) + 10 = 50 dp.
  - Deviations (minor, keep the look; to doc 09 in 5.4):
    1. **48 dp targets** for both actions. D4 keeps the 10 dp vertical padding, which would make the row 68 dp, 18 dp
       taller than the legacy one. Instead the row keeps the legacy 50 dp: 1 dp vertical padding around the 48 dp
       targets, and the message keeps its own 9 dp, so the text sits where the legacy text did. The close target is
       48 dp wide, so the icon is 12 dp from the screen edge (legacy 8 dp, the row's end padding dropped to 0); the
       button-to-icon gap is kept (23 dp from the text's end to the icon).
    2. **Basque texts** (the legacy library had es/en only: Basque users saw English).
    3. **Polite live region** on the banner (the legacy view announced nothing).
    4. **Close label** "Cerrar el aviso de nueva versión" (the legacy icon had no content description).
    5. **Dismiss per version** and the downloaded state (behaviour, already in the spec).
  - Contrast: purple on green_light 6.2:1, black on green_light 13.4:1: no fix needed. No important legacy UX
    problem to bring to the user. The legacy banner was not captured: it only shows after a Play update.

## 2. Dependency and domain rules (D1, D2, D6)

- [x] 2.1 Add Play `app-update-ktx` (approved in doc 01, Festiverso uses 2.1.0; take the current stable) to `libs.versions.toml` (version + library). Add it to `shared`'s `androidMain` dependencies only. Verify that `./gradlew :shared:compileAndroidMain` (or the AGP 9 KMP equivalent) succeeds and the iOS compilation is untouched.
- [x] 2.2 Copy the golden feature layout to `features/appupdate/{data,domain,ui}`. Write the `domain` types `AppUpdateChecker`, `StoreUpdate` and `DownloadStatus` (D1). Write the failing `commonTest` tests first, then the code:
  - `compareVersions` and `isUpdateAvailable`, covering `2.0` > `1.9.9`, `2.0` == `2.0.0`, `1.10` > `1.9`, a non-numeric part, the minimum OS and no result;
  - `appUpdateBanner(...)`, one test per D2 rule.

  Verify that the tests pass with `./gradlew :shared:testAndroidHostTest --tests '*appupdate*'`.
  - **Done 2026-11-25.** `domain/AppUpdateChecker.kt` (interface, `StoreUpdate`, `DownloadStatus`), `AppUpdateBanner.kt`
    (the type and `appUpdateBanner()`), `StoreVersions.kt` (`AppStoreRelease`, `compareVersions`, `isUpdateAvailable`),
    and `UpdateFlow.kt` (`chooseUpdateFlow`: D5's flow-type order as a pure function, so it is tested on the JVM).
    Tests: `StoreVersionsTest` (8), `AppUpdateBannerRulesTest` (6), `UpdateFlowTest` (4). The tests were written
    before the code in each file, but not run red first. Run with the data tests below: 33 tests, 0 failures.

## 3. Data: lookup, dismissed version, repository (D2, D6)

- [x] 3.1 `AppStoreLookupDto` + `AppStoreLookupRemoteDS(client)` through `safeRequest`. Steps:
  - Capture one real lookup answer for a public app as a test fixture (`curl 'https://itunes.apple.com/lookup?bundleId=<public app>&country=es'`, without sending any project or user data). Note its `Content-Type`.
  - Write a `MockEngine` test that answers with that fixture and with `Content-Type: text/javascript`, plus tests for an empty `results`, a 500 and a malformed body.
  - Verify that the tests pass.
  - **Done 2026-11-25.** Named `AppStoreLookupResponse` / `AppStoreAppResponse`, not `…Dto`: doc 06 names DTOs
    `<X>Response`, and Konsist's "no `*Response` in `ui/`" rule then covers them. Fixture
    `fixtures/AppStoreLookupFixture.kt`: the untrimmed answer for Wikipedia (`org.wikimedia.wikipedia`, `country=es`),
    `Content-Type: text/javascript; charset=utf-8`. The plain client is the common `createAppStoreHttpClient(engine, json)`,
    so the test uses the production one. `AppStoreLookupRemoteDSTest`: 6 tests (real answer + request parameters, no
    country, empty results, no version/URL, 500 → `Error`, HTML body → `UnexpectedError`), all pass.
- [x] 3.2 `AppUpdateLocalDS` (key `app_update_dismissed_version`, a `Flow` + setter). Test it with `MapSettings`. Verify that the test passes.
  - **Done 2026-11-25.** `AppUpdateLocalDSTest` (Turbine over `MapSettings`): passes.
- [x] 3.3 `AppUpdateRepository` (D2): `checkOnce()`, which skips when `AppConfig.isDebug`, and `banner: Flow<AppUpdateBanner>`, with `dismiss(version)`, `closeForThisRun()`, `startUpdate()`, `completeUpdate()` and `onResumed()`. Add a `FakeAppUpdateChecker` in `commonTest`. Test:
  - two `checkOnce()` calls ask the checker once;
  - a cancelled check runs again;
  - a debug build skips the check;
  - a failed (`null`) check shows `Hidden`;
  - a dismissed version stays hidden and a different one shows;
  - `Downloaded` ignores the dismissal;
  - close on `Downloaded` lasts only for the run.

  Verify that the tests pass.
  - **Done 2026-11-25.** `AppUpdateRepositoryTest`: 8 tests (the seven above plus the actions reaching the checker),
    all pass. The check is guarded by a `Mutex`, so two concurrent first checks also ask once.

## 4. Platforms (D5, D6)

- [x] 4.1 Android: `CurrentActivityHolder` (it tracks only `ComponentActivity`, by weak reference, cleared on destroy), registered in `MesApp.onCreate`. Verify with a device test that a plain `Activity` is ignored and that a destroyed activity clears it.
  - **Done 2026-11-25.** `androidMain/util/CurrentActivityHolder.kt` (app-wide: later permission dialogs can use it),
    a Koin single registered by `MesApp.onCreate`. `CurrentActivityHolderTest` (2 tests) passes on the phone (6.3).
- [x] 4.2 Android: `AndroidAppUpdateChecker(appUpdateManager, activityHolder, installerSource, context)` (D5):
  - the installer rule;
  - one `requestAppUpdateInfo()`;
  - the flow-type order;
  - the `market://` and https fallback;
  - `downloadStatus` as a `callbackFlow`;
  - `completeUpdate()`;
  - `onResumed()` only after an immediate flow was started.

  Write `androidDeviceTest` tests with `FakeAppUpdateManager` for:
  - available and not available;
  - not from Play → `null`;
  - priority 4 + immediate allowed → immediate;
  - priority 0 → flexible;
  - flexible not allowed → immediate;
  - neither allowed → store intent;
  - accept + download → `Downloading` then `Downloaded`;
  - download failure → `Failed`;
  - `completeUpdate`.

  Verify with the device run in section 6.
  - **Done 2026-11-25.** `androidMain/features/appupdate/data/AppUpdateChecker.android.kt` (in `data`, as the iOS one,
    which uses the RemoteDS: `domain` depends on nothing), with `InstallerSource` (a `fun interface`) and
    `packageManagerInstallerSource(context)`. Deviations from D5, both behaviour-preserving:
    - `downloadStatus` is a `StateFlow` fed by an `InstallStateUpdatedListener` registered once by the single, not a
      per-collector `callbackFlow` + `stateIn`: the repository has no scope, and a `callbackFlow` collected only while
      the banner is observed would miss a download that finishes while a detail screen is open.
    - The flow choice is the common `chooseUpdateFlow` (JVM-tested). Play lets one `AppUpdateInfo` start one flow, so
      the check's info serves the first tap and later taps ask for a fresh one (tested: "a second tap").
    `AndroidAppUpdateCheckerTest`: 10 tests (the nine above plus the second tap; "neither allowed" uses the fake's
    `setUpdateAvailable(code, 99)`, an `ActivityMonitor` blocks and counts the `market://` intent), all pass (6.3).
- [x] 4.3 iOS: `IosAppUpdateChecker(remoteDS, appInfo)` (bundle id, region country or none, `systemVersion`, `openURL(trackViewUrl)`, `flowOf(None)`). Bind the plain client `HttpClient(get<HttpClientEngine>())` with the JSON converter for `application/json` and `text/javascript`. Verify that `:shared:compileKotlinIosSimulatorArm64` succeeds.
  - **Done 2026-11-25.** `iosMain/features/appupdate/data/AppUpdateChecker.ios.kt`. The plain client is the common
    `createAppStoreHttpClient(engine = get(), json = get())`, built inside the RemoteDS binding (no second `HttpClient`
    binding). `compileKotlinIosSimulatorArm64` and `compileTestKotlinIosSimulatorArm64` succeed.
- [x] 4.4 Koin wiring:
  - `AppUpdateLocalDS` and `AppUpdateRepository` in `dataModule`, under `// --- appupdate ---`;
  - `AppUpdateViewModel` in `viewModelsModule`;
  - `AppUpdateManager`, `CurrentActivityHolder` and `AppUpdateChecker` in the Android `platformModule`;
  - the plain client, the RemoteDS and `AppUpdateChecker` in the iOS `platformModule`.

  Verify that `KoinGraphTest` passes (extend it if it lists the platform bindings).
  - **Done 2026-11-25.** As listed; `MesApp` also calls `koin.get<CurrentActivityHolder>().register(this)`. `KoinGraphTest`
    passes unchanged (its `Context` extra type covers the new Android bindings).

## 5. UI (D3, D4)

- [x] 5.1 Strings: the five keys of D4 in `values/strings.xml` (es) and `values-eu/strings.xml` (eu). Verify that the resources build (`generateComposeResClass`) and both files have the five keys.
  - **Done 2026-11-25.** Five keys in both files (D4 texts); `StringResourcesTest` passes; the build generated them.
- [x] 5.2 `AppUpdateViewModel` (`state: StateFlow<UiState>`; `onUpdate`, `onRestart`, `onClose`, `onResumed`; `checkOnce` in `init`). Write the `commonTest` tests first: the state follows the repository; `onClose` on `Available` stores the version; `onClose` on `Downloaded` does not; `onRestart` calls `completeUpdate`; `onUpdate` calls `startUpdate`. Verify that they pass.
  - **Done 2026-11-25.** `AppUpdateViewModelTest`: 5 tests (plus "a second ViewModel does not ask again"), pass on the JVM
    and on the phone.
- [x] 5.3 `AppUpdateBanner` composable (D4) and the `updateBanner` slot in `HomeScreen`, inside the drawer content above the `Scaffold`, wired in `home/ui/navigation.kt`. Add a `LifecycleResumeEffect` → `onResumed()`. Write `androidDeviceTest` UI tests with a stateless `AppUpdateBannerContent`:
  - the es texts and the uppercase button;
  - the close label;
  - the button order;
  - the 48 dp targets;
  - the polite live region;
  - the downloaded texts;
  - the Basque message wrapping with the button still shown.

  Add a home layout test: the banner sits between the toolbar and the tab, the drawer covers it, and without an update the tab starts right below the toolbar. Verify with the device run in section 6.
  - **Done 2026-11-25.** `features/appupdate/ui/AppUpdateBanner.kt` (`AppUpdateBanner` + `AppUpdateBannerContent`);
    `HomeScreen`/`HomeLayout` take `updateBanner`, drawn in a `Column` above the `Scaffold` (weight 1) inside the
    drawer content. The row keeps the legacy 50 dp (deviation 1 of 1.2). The tests are in `composeUiTest` (doc 06:
    they run on the device and on iOS). `AppUpdateBannerUiTest`: 8 tests; CMP's ui-test has no
    `assertTouchHeightIsAtLeast`, so a helper checks `touchBoundsInRoot`. "Basque wrapping": a common UI test cannot
    switch the resources to Basque, so the test wraps the message with font scale 2 at 320 dp and checks both actions
    stay on screen; the Basque texts were captured in 6.5. `HomeLayoutUiTest`: 2 new tests (banner between toolbar
    and tab, drawer over it; no banner → tab right below the toolbar).
- [x] 5.4 Record the deviations from 1.2 in doc 09 (the fixes table and the banner component entry). Verify by listing the rows added.
  - **Done 2026-11-25.** Doc 09: the components row `SimpleAppUpdateView` → `AppUpdateBannerContent`; the screen note
    "Update banner"; four fixes rows (48 dp targets in the legacy height, Basque texts, live region + close label,
    dismiss per version).

## 6. Verification

- [x] 6.1 Run `./gradlew :shared:testAndroidHostTest` and paste the summary. Run `./gradlew :androidApp:assembleDebug`. Run the architecture grep (`grep -rnE "^import (android|java|platform)\." shared/src/commonMain` prints nothing).
  - **Done 2026-11-25.** `testAndroidHostTest`: 556 tests in 71 classes, 0 failures, 0 errors, 0 skipped.
    `:androidApp:assembleDebug`: success. The architecture grep prints nothing.
- [x] 6.2 iOS: compile the `iosSimulatorArm64` main and test sources. State that `iosSimulatorArm64Test` and the Xcode run were not done (they need a Mac); the iOS checks go to plan action 1 (7.1).
  - **Done 2026-11-25.** `compileKotlinIosSimulatorArm64` and `compileTestKotlinIosSimulatorArm64` succeed on Linux.
    `iosSimulatorArm64Test` and the Xcode run were **not** done (they need a Mac): to plan action 1 in 7.1.
- [x] 6.3 Device tests on the phone (`ANDROID_SERIAL` = the Redmi Note 8T; `am instrument` with the kept test package): `AndroidAppUpdateCheckerTest`, `CurrentActivityHolderTest`, `AppUpdateBannerUiTest` and the home layout tests. Paste the results. Android 15 (insets) and the Android 8.1 run of the UI tests need an emulator: **ask the user** whether one may be started (one at a time). Without a yes, record it as a follow-up.
  - Phone run 2026-11-25 (Android 11): `AndroidAppUpdateCheckerTest`, `CurrentActivityHolderTest`,
    `AppUpdateBannerUiTest`, `HomeLayoutUiTest` → `OK (23 tests)`; `-e package …features.appupdate` (the common tests on
    the device too) → `OK (56 tests)`. First run: 2 failures, both fixed — the live region was set after the padding (48
    vs 50 dp bounds: moved before it), and an exact dp comparison on the 2.75 density phone (0.18 dp off: 0.5 dp
    tolerance).
  - Emulators (the user allowed both, one at a time, 2026-11-25): `Pixel_4_API_27` (Android 8.1) and
    `Pixel_8_Pro_API_35` (Android 15), the same four classes plus the temporary capture test → `OK (25 tests)` on each.
    Both emulators stopped afterwards; nothing on them was changed.
- [x] 6.4 Manual check on the phone (`installDebug`):
  - the home screen shows no banner (debug build), and nothing else on the home screen moves (compare with a capture before the change);
  - there is no update notification and no notification-permission prompt after an update over the legacy app.

  Record what was checked.
  - **Done 2026-11-25** (phone, Android 11, `installDebug`): the home screen shows no banner and the entity list starts
    right below the toolbar (`/tmp/claude-1000/-home-julio-AndroidStudioProjects-MES-Mobile-App/35ad6422-57cd-4b8d-89aa-180c6b5ccf1c/scratchpad/home-after.png`); the logcat shows the U18 Koin bindings resolving and no
    `AppUpdate` warning (the debug build skips the check). No job is scheduled for the app's uid
    (`dumpsys jobscheduler`) and it posted no notification; Android 11 has no notification permission to prompt for.
    Not done: a capture *before* the change (the debug slot is empty by construction, pinned by
    `HomeLayoutUiTest.withoutAnUpdateTheTabStartsRightBelowTheToolbar`), and an update over the legacy *release*
    app (the legacy debug build has another package; WorkManager is not in the runtime classpath, design Context).
- [x] 6.5 Visual comparison (doc 09): capture the banner through the UI test harness on the emulator (es and eu, Android 8.1 and 15). Compare it with the legacy layout values (1.2) and, if one was captured, the legacy banner. Every difference is either a recorded deviation or fixed. Verify by listing the capture paths and the differences here.
  - Phone capture 2026-11-25 (Android 11, through a temporary capture test, removed): es
    `/tmp/claude-1000/-home-julio-AndroidStudioProjects-MES-Mobile-App/35ad6422-57cd-4b8d-89aa-180c6b5ccf1c/scratchpad/banner-android11.png`, eu `/tmp/claude-1000/-home-julio-AndroidStudioProjects-MES-Mobile-App/35ad6422-57cd-4b8d-89aa-180c6b5ccf1c/scratchpad/banner-android11-eu.png` (both states).
    Measured: row 50.2 dp; the close glyph 16.4 dp from the edge (legacy about 13: deviation 1); the Basque texts fit on
    one line. No other difference from the 1.2 values.
  - Emulator captures: Android 8.1 `/tmp/claude-1000/-home-julio-AndroidStudioProjects-MES-Mobile-App/35ad6422-57cd-4b8d-89aa-180c6b5ccf1c/scratchpad/banner-api27-es.png`, `/tmp/claude-1000/-home-julio-AndroidStudioProjects-MES-Mobile-App/35ad6422-57cd-4b8d-89aa-180c6b5ccf1c/scratchpad/banner-api27-eu.png`; Android 15
    `/tmp/claude-1000/-home-julio-AndroidStudioProjects-MES-Mobile-App/35ad6422-57cd-4b8d-89aa-180c6b5ccf1c/scratchpad/banner-api35-es.png`, `/tmp/claude-1000/-home-julio-AndroidStudioProjects-MES-Mobile-App/35ad6422-57cd-4b8d-89aa-180c6b5ccf1c/scratchpad/banner-api35-eu.png`. Each row 50 dp (138 px at 2.75, 150 px at 3.0), the
    Basque texts on one line, the same layout on both versions. The legacy banner was not captured (needs a Play
    update). Differences from the legacy values: only the recorded deviations of 1.2 (48 dp targets, the icon 4 dp
    further in, Basque, live region, close label). The capture test was removed after the runs.

## 7. Docs, inventory and plan

- [x] 7.1 Update the docs, and verify each change by listing it here.
  - **`docs/migration/inventory.md`:**
    - the U18 row ✅, with its deliberate differences (dismiss per version, flexible flow, Basque, iOS);
    - §3, the "App update" row;
    - §4, the graph and the order (next U17);
    - §5.1, `pref_last_version_notified` dropped;
    - §6, which pins the U18 test classes;
    - §7.6, marked as done, with the deviations of D1, D3 and D5 (names, home only, `startUpdateFlow`).
  - **`docs/plan.md`:**
    - the phase 3 status;
    - plan action 1 (the Mac list): the iOS lookup with a published app, the store page, the region country, and the banner on iOS;
    - Phase 2: a check on the internal testing track (an older build, then a newer release: flexible, restart, priority 4 immediate, an interrupted immediate update);
    - the new Basque strings in plan item 5;
    - any device check left as a follow-up.
  - **Doc 05:** the `AppUpdateChecker` row and `CurrentActivityHolder`.
  - **Doc 01:** `app-update-ktx` moves from the approved catalog to in use.
  - **Done 2026-11-25.** Inventory: the U18 row ✅ with its differences; §3 "App update" ✅ with the implementations;
    §4 graph ✅ and order item 12 (next U17; crash reporting renumbered 14); §5.1 `pref_last_version_notified` dropped
    (removed by `LegacyDataMigration` after review finding M1); §6 U18 row with the pinned test classes; §7.6 marked done with the D1/D3/D5
    deviations. Plan: the phase 3 status (next U17); action 1 (Mac) the U18 iOS checks; action 2 (Phase 2) the
    track check of the Play flows; action 3 next U17; action 5 the five Basque strings. Doc 05: the `AppUpdateChecker`
    row, both `platformModule` listings, the `CurrentActivityHolder` paragraph (replacing "set from `MainActivity`"),
    and `MesApp`'s registration line. Doc 01: `app-update-ktx` in use since U18 (2.1.0). Device follow-ups go to the
    plan once 6.3/6.5 are settled.

## 8. Review

- [x] 8.1 Run `/update-docs` and record what else it changed.
  - **Done 2026-11-25.** `data-model.md` invariant 4: `pref_last_version_notified` listed and its decision (dropped,
    removed). `backend-standards.md` Platform Services: the plain client for a non-MES API (a common factory over
    the engine single, the real content type), a listener-fed `StateFlow` for platform events that outlive a screen,
    `CurrentActivityHolder`, and `AppUpdateChecker` done. `frontend-standards.md` Testing: the touch-target check via
    `touchBoundsInRoot`, switching resources to Basque in an Android capture (`Locale.setDefault`, not
    `LocalConfiguration`), and checking an outgoing intent with an `ActivityMonitor`; UI traps: semantics after
    padding measures the inner bounds, dp tolerance on dense phones. Main specs: none touched (`app-shell`'s drawer
    requirement still holds; `app-update` is created at archive).
- [x] 8.2 Run `/adversarial-review` on the change. Fix or answer every finding, and record the outcome here.
  - **Done 2026-11-25** (same session as the implementation, not an independent one). Verdict: PASS WITH GAPS.
    - **M1 (fixed, code):** `pref_last_version_notified` was "dropped, left in place", against the §5.1 rule that
      dropped keys are removed by `LegacyDataMigration`. Checked in the AAR (`CheckAppUpdateWorker`: unprefixed, default
      SharedPreferences, int). Now removed; `LegacyDataMigrationTest.legacyUpdateLibraryVersionIsDropped`; inventory
      §5.1 and `data-model.md` updated.
    - **M2 (fixed, tests):** `onResumed()` (spec "Android interrupted immediate update") had no test. The fake keeps
      its immediate flow "visible" after acceptance, so the test wraps it (`CountingAppUpdateManager`, delegation) and
      counts the flows started: an accepted immediate update is started again on resume; without one, nothing.
      `AndroidAppUpdateCheckerTest` → `OK (12 tests)` on the phone.
    - **Q1 (follow-up, plan item 14):** the polite announcement is pinned by semantics only; TalkBack was not tried on
      a real banner (the live region sits on the row, whose texts are its children).
    - **Minor, accepted:** the iOS plain client has no timeout of its own (Darwin's default; a hung lookup only means
      no banner); the banner takes no horizontal insets (landscape is a non-goal); the Basque wrap UI test uses a
      font scale (the Basque texts were captured instead); the legacy banner was never captured live (design Risks).
    - Rerun after the fixes: `testAndroidHostTest` 557 tests, 0 failures; `assembleDebug` and
      `compileKotlinIosSimulatorArm64` succeed.

## Workflow follow-up

- Commit (only with the user's explicit go-ahead, `/commit`), leaving the unrelated harness update out.
- `/openspec-archive-change migrate-app-update`, which creates the `app-update` spec.
