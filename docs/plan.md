# Migration plan: legacy Java Android app → Kotlin Multiplatform

Goal: migrate the legacy Java Android app to this KMP project (Android + iOS, Compose Multiplatform)
incrementally, replicating the architecture of the Festiverso KMP project (`~/KMPProjects/Festiverso`).

## Current status (2026-10-27)

| Phase                                              | Status                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| -------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 0. Extract architecture spec from Festiverso       | ✅ Spec written and revised (2026-11-19, `docs/architecture-improvements-proposal.md`)                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                       |
| 0b. Validate spec with a real feature in `:shared` | ✅ Android (2026-11-20) — News + Nodes built, 89 host + 7 device tests, verified on emulators (Android 8.1 and 15); ⏳ iOS needs a Mac                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |
| 1. Inventory of the Java app                       | ✅ Inventory written (2026-11-20, `docs/migration/inventory.md`); decisions in §7, all questions settled                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                     |
| 2. Release pipeline (internal testing track)       | ⬜ Not started                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |
| 3. Feature-by-feature migration to parity          | 🔄 U1 app shell (2026-11-20, `migrate-app-shell`), U2 + U3 categories and entities list (2026-11-21, `migrate-entities-list`) U4 entity detail (2026-11-21, `migrate-entity-detail`), U6 offers and Highlighted (2026-11-22, `migrate-offers`) and U7 + U8 login, session and registration (2026-11-23, `migrate-session`) done on Android; U0–U8 rebuilt with the legacy look (2026-11-23, `ui-legacy-parity`) U11 member card (2026-11-23, `migrate-member-card`) and U12 member check (2026-11-24, `migrate-member-check`) and U9 profile (2026-11-24, `migrate-profile`) done on Android; U10 favourites parked (2026-11-24, not defined yet); U5 map (2026-11-24, `migrate-map`) done on Android (checked on a phone); U15 onboarding (2026-11-24, `migrate-onboarding`) done on Android (checked on a phone); U16 language picker (2026-11-24, `migrate-language-picker`) done on Android (checked on a phone and an Android 15 emulator); U18 app update notice (2026-11-25, `migrate-app-update`) done on Android (checked on a phone; the Play flows with `FakeAppUpdateManager`); U17 push notifications (2026-11-25, `migrate-push`) done on Android (checked on a phone, Android 8.1 and 15 emulators, and with Firebase console pushes on the phone; follow-ups in action 3). Every feature unit is done except the parked U10 |
| 4. Parity release replacing the legacy app         | ⬜ Not started                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                               |

### Done so far

- Analysed Festiverso: build setup, DI, API layer, Room database, a full feature (`bands`),
  auth/profile flows, `RefreshAllDataUseCase`, navigation, entry points, platform code.
- Decisions taken:
  - Spec is **normalized** Festiverso: same structure and stack, one pattern per concern;
    every deviation is listed in `architecture/08-differences-from-festiverso.md`.
  - **Keep the MES AGP 9 template modules** (`:shared` + `:androidApp` + `iosApp`) instead of
    Festiverso's single-module layout.
  - Docs in **English**.
  - **Core library stack mandatory**; Festiverso's other libraries are an "approved when needed" catalog.
- Written:
  - `docs/architecture/README.md` and `01`–`08` (see index there).
  - `CLAUDE.md` at the project root with the hard rules and commands.
- Not yet done: no build files changed, no code written, and the example code in the spec
  has not been compiled.

### Spec revision (2026-11-19)

The doc 08 normalizations were reviewed and the spec revised following
`docs/architecture-improvements-proposal.md` (decisions D1–D10 and corrections T1–T14): Navigation 3,
`UiAction` compare-and-clear + message queue, content scoped to (node, language), `SecureStorage` and
401 → login, observable Settings, Kermit, `ApiResult.UnexpectedError`, `replaceAll` syncs, tests over
`MockEngine` + fake DAOs with Koin `verify()`/Konsist/detekt. Static `AppTheme` confirmed (no per-node branding).

Still open:

- D3 (offline-first UX contract and sync policy) — deferred.
- iOS: sources compile on Linux, but the framework link, `iosSimulatorArm64Test` and an Xcode run need a Mac.
- The common back handler (`navigationevent-compose`) is to be tried later; `AppBackHandler` stays.

### Questions to settle before Phase 2

- Targets: ship iOS at the same time, or Android first?
- ~~Does the Java app keep an on-device database whose data must survive the migration?~~ No database: only
  SharedPreferences keys, each migrated or dropped (`docs/migration/inventory.md` §5).
- ~~Strangler or parity release?~~ One release at parity (2026-11-20, inventory Q8): the legacy app stays in the
  store unchanged until the KMP app does everything it does, then the KMP app replaces it as an update.

---

## Phase 0 — Architecture spec

Output: `docs/architecture/` + `CLAUDE.md` (done).

**0b — validate the spec: done for Android (2026-11-20)**, OpenSpec change `validate-spec-with-news-feature`.
The golden feature is the real **News** feature (plus a minimal **Nodes** feature and the content-scoped
sync); doc 07 is generated from its compiled code. 89 host tests (incl. Koin graph and Konsist architecture
checks) pass and the app was verified on an Android 15 emulator against the live API. Spec fixes found while
building are recorded in the change's `tasks.md` notes. **Pending: iOS** (framework link, iOS tests, Xcode run
on a Mac). Steps followed:

1. Add the core libraries to `libs.versions.toml` and `shared/build.gradle.kts`
   (Ktor, Koin, Room 3 + KSP + schemas, multiplatform-settings + coroutines, Kermit, datetime, Navigation 3
   + lifecycle-viewmodel-navigation3, Coil, serialization; test libraries and Konsist/detekt from doc 01).
2. Create the infrastructure: `api/ApiWrapper.kt`, `api/ApiEndpoint.kt`, `database/`, `di.kt` + `platformModule`,
   `SessionHolder`, `shared/ui/` (`AppScaffold`, `LoadingIndicator`, `UiError`…), `theme/`, `shared/navigation/`.
3. Android `Application` class with `initKoin`, and iOS `initKoinIos()`.
4. Build Android and iOS, and run the tests. Fix the spec wherever reality differs.

This infrastructure becomes the foundation for the migration.

## Phase 1 — Java app inventory

Add the Java codebase read-only (`/add-dir <path>`) and produce `docs/migration/inventory.md`:

1. **Feature list**: each screen or flow and its dependencies, grouped into vertical migration units.

2. **Library mapping**, checked against the catalog in doc 01:
   
   | Java/Android                  | KMP target             |
   | ----------------------------- | ---------------------- |
   | Retrofit/OkHttp               | Ktor client            |
   | Gson/Moshi                    | kotlinx.serialization  |
   | Room/SQLite                   | Room 3                 |
   | RxJava / AsyncTask / LiveData | Coroutines + Flow      |
   | Dagger/Hilt                   | Koin                   |
   | `java.time` / `Date`          | kotlinx-datetime       |
   | SharedPreferences             | multiplatform-settings |

3. **Platform-bound code** (camera, scanners, Bluetooth, NFC, printers, location…). Each becomes
   an interface in `commonMain` with implementations per platform (doc 05).

4. **Dependency order** between features, so shared models and services are migrated first.

5. **Data compatibility**: the existing DB schema and preference keys on devices, and the migration path for them.

6. **Test coverage gaps**: areas that need characterization tests before porting.

## Phase 2 — Release pipeline

No strangler (inventory Q8): the legacy Java app is not imported and no Java bridges are written. The
legacy app keeps shipping from its own repository, unchanged, until the parity release.

1. Signing and versioning for `:androidApp`: same `applicationId` and signing key as the legacy app,
   versionCode above the legacy's last published one (`devops.md`).
2. A Google Play **internal / closed testing** track for the KMP app, so each migrated unit reaches
   testers while the public keeps the legacy app; TestFlight for iOS.
3. CI builds all targets and runs the tests.

## Phase 3 — Per-feature migration loop

Order: the inventory's units in the order of its §4. For each unit (one OpenSpec change):

1. **Spec the slice**: the change's proposal and specs, with the current behavior, edge cases, and a map
   from Java classes to target files and layers (from the inventory).
2. **Lock down behavior**: characterization tests, or recorded API contracts.
3. **Generate the Kotlin code from the spec** (`docs/architecture/`), not by line-by-line translation
   (don't use the IDE Java→Kotlin converter for shared code).
4. **Migrate or drop the legacy device data** the unit owns (inventory §5.1) in `LegacyDataMigration`.
5. **Build the UI** in Compose Multiplatform and wire its routes, replicating the legacy XML layouts
   (`docs/architecture/09-legacy-ui.md`): analyse the legacy layouts first, bring important legacy UX problems
   to the user, and compare screenshots of the new and legacy screens before closing the unit.
6. **Ship to the testing track** and mark the unit done in the inventory.

Tooling: a `/migrate-feature <name>` skill that runs this loop and pauses for review after
step 1 and after the data/domain layers.

## Phase 4 — Parity release

When every unit is done:

1. Test the update path on devices with the last legacy release installed (logged in as a person and as
   an entity, Basque on Android < 13, push topics, App Links).
2. Publish the KMP app as an update of `net.mercadosocial.moneda` (staged rollout), and the iOS app.
3. Archive the legacy repository.

## Next actions

1. Verify iOS on a Mac. **`./gradlew :shared:iosSimulatorArm64Test`: ✅ 723 tests, 0 failures (2026-11-25, Xcode
   26.6, iPhone simulator).** The first run had 16 failures, now fixed:
   - 12 timeouts (`LoginViewModelTest`, 3 in `HighlightedViewModelTest`): test classes build their ViewModel in property
     initializers, before `@BeforeTest` set the test Main dispatcher, so `viewModelScope` captured the real main
     queue, which a blocked test never runs. `ViewModelTest` now sets it in its constructor. On the JVM the same
     ViewModels had run on `Dispatchers.Default`, which explains the flaky `wrongPasswordShowsTheLegacyText` (item 7).
   - The news and offer details (`…RemovedLaterBySyncIsNotFetchedAgain`): a sync removing a just-fetched item showed
     "loading" again until the fetch coroutine ended. The fetch now ends in the same emission that shows the row.
   - `OfferDetailContentUiTest` (2): the iOS test window is 1024 × 768 dp, where the full-width banner pushes the
     entity off-screen, so the tap missed it. The test scrolls to it and compares unclipped positions; the same cause
     as the phone failures in item 7.

   Still to do: build and run `iosApp` in Xcode. Include
   U4's maps picker (Apple Maps, and Organic Maps / OsmAnd / Google Maps when installed: check each app's URL
   format opens the right place) and the `tel:` / `mailto:` links of the entity detail. U6: the Highlighted list,
   the offer detail (banner full screen, entity link, discount lines) and the offer tap in the entity detail.
   U7/U8: login and the reset dialogs, "Ir al correo" (`message://`, Apple Mail), the drawer's account header and
   avatar, logout, the token in the Keychain across launches, and the registration links. `ui-legacy-parity`: a
   visual check of every screen against the Android captures (fonts, the toolbar and drawer below it, the filter
   side panel, the title bands, the gradients, the node dialog, the legacy messages), with the iOS dark mode on
   (the app stays light). U11: the member card's QR code (QRose on iOS) and its quiet zone, the round avatar, the intro dialog once, and a
   login from the card returning to the card. U12: the scanner (EasyQRScan on AVFoundation, the camera permission
   text in `Info.plist`) and a real scan, the typed member id, the check dialogs. Later, iOS universal links for
   `/socia`: the public site's `apple-app-site-association` and the Associated Domains entitlement (deferred by
   the user). U9: the profile screen and its dialogs, the camera permission prompt (moko-permissions, the
   `NSCameraUsageDescription` text), the camera and photo pickers (FileKit: `UIImagePickerController`, `PHPicker`)
   and `IosImageProcessor` (a portrait camera photo comes out upright and 800 px wide), the deletion e-mail in
   Apple Mail, and the logout. U5: that `iosApp` links MapLibre's static library with no Xcode change (the klibs
   bundle it), then the map: tiles, attribution, pan and zoom, the clusters and their counts, the marker bubble and
   the detail, the camera kept on return. U15: the onboarding pager on iOS (swipe, the cards' cross-fade, the logo, the next
   button, no back key), the last page's choose-then-confirm, and a member-card link opened over the onboarding.
   U16: the drawer's "Cambiar idioma" and its dialog, the switch to Basque in place (texts and content, on the home
   screen, which returns to "Entidades"), Basque after a relaunch (`AppleLanguages`), the app's language page in
   iOS Settings (`CFBundleLocalizations`) and a change made there. Risk (design D5): if `NSLocale.preferredLanguages`
   does not follow a new `AppleLanguages` value until a relaunch, the in-place switch fails; its fallback (a
   "restart the app" notice) changes the spec, so it goes to the user.
   U18: once the iOS app is in the App Store, the update banner with an older build installed (the lookup with the
   device's region country, a region whose store lacks the app showing nothing), "ACTUALIZAR" opening the App Store
   page, no banner in a debug build, and the banner's look and VoiceOver announcement.
   U17 (push; the shared code and `initPush()` compile, nothing calls it yet). Mac steps, in order:
   - add an iOS app (bundle id of `iosApp`) to the instance's Firebase project and put its `GoogleService-Info.plist`
     in `iosApp/iosApp/`, git-ignored like `google-services.json` (README);
   - upload an APNs authentication key to the Firebase project (Cloud Messaging settings);
   - add the `firebase-ios-sdk` Swift package (FirebaseMessaging ≥ 12.14.0) to `iosApp`: the framework exports
     KMPNotifier, which needs it to link;
   - enable the Push Notifications and Background Modes → Remote notifications capabilities;
   - in `iOSApp.swift`, an `AppDelegate` (`@UIApplicationDelegateAdaptor`) whose `didFinishLaunching` calls
     `FirebaseApp.configure()`, then `MainViewControllerKt.initPush()` (after `initKoinIos()`), sets
     `Messaging.messaging().apnsToken` in `didRegisterForRemoteNotificationsWithDeviceToken`, and forwards
     `didReceiveRemoteNotification` to `KMPNotifier.shared.onApplicationDidReceiveRemoteNotification`;
   - then on a device: the permission prompt on the first Highlighted visit (and never again), a push in the
     foreground (the dialog, no banner), in the background and with the app closed (tap → the detail, once), and
     the topics in the log.
2. Phase 2: signing and the Play internal testing track. On the track, check U18's Play flows for real: install an
   older build from the track, publish a newer one, then the flexible flow (consent, download, "Actualización
   descargada", "REINICIAR" restarting on the new version, and the downloaded banner after closing the app
   before restarting), a release with priority 4 (the immediate flow), and an immediate update left and resumed.
3. U17 by hand with the Firebase console: ✅ on the phone (`migrate-push` task 10.3, 2026-11-25): foreground
   dialogs, background and swiped-away taps, an unsynced id, rotation. Still to check: the Android 8.1 notification
   look and TalkBack on the dialog (send to a debug token only, `adb logcat | grep "FCM token"`; custom data
   `event=notification`, `type`, `id`, and `proveedora`). An app stopped with `am force-stop` gets no pushes until
   one of its components starts. Follow-ups from the `migrate-push` adversarial review (2026-11-25), recorded, not
   fixed:
   - `NavigationViewModel` keeps one pending action, so a notification tapped while a "session expired" redirect
     is still waiting (app in the background) replaces it and the redirect to Login is lost. Deep links already
     behaved this way; a queue of actions would fix both.
   - Reopening the app from Recents after backing out of it replays the launch intent, so a notification's detail
     (or a deep link) opens again (`FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY` is not checked). Most likely the legacy
     app did the same.
   - Data-only pushes, which the app posts itself (design D5, never sent by the server), are tested on the JVM only.
     Then Phase 3 is complete but for U10 (favourites, the only user of
     `PUT consumer/`) is parked until the feature is defined (2026-11-24); its planned change `migrate-favourites`
     keeps the legacy analysis, the server's observed fields and the decisions so far.
4. Check the entities list's scrolling on real hardware: the emulators render in software, so U3 could not
   measure it.
5. Native review of the Basque strings written for the app rather than taken from the legacy app: the new
   U1 texts, `entity_image` (U3), U4's `entities_benefits`, `entity_not_available`, `previous_photo`,
   `next_photo` and `cancel`, U6's `offer_discount_x`, `offer_discounted_price_x` and `offer_not_available`, and
   U7's `field_required` and `user_avatar`, and `ui-legacy-parity`'s `show_password`, `hide_password` and
   `close_filter` (`dialog_back`, `published` and `change_social_market_warning` come from the legacy app); U12's `open_settings` ("Ezarpenak ireki"); U9's `take_photo` ("Argazkia atera") and `choose_from_gallery`
   ("Galeriatik aukeratu"), the profile's image-source dialog (the legacy system chooser had no texts). Also `cancel` ("Utzi", U4): the legacy app has "Ezeztatu".
   U18's update banner (the legacy library had no Basque): `new_version_available` ("Bertsio berria eskuragarri!"),
   `update_app` ("Eguneratu"), `update_downloaded` ("Eguneraketa deskargatuta"), `restart_app` ("Berrabiarazi") and
   `close_new_version_notice` ("Bertsio berriaren abisua itxi"). U17's channel texts: `channel_news_offers_name`
   ("Albisteak eta eskaintzak") and `channel_news_offers_description` ("Merkatu Sozialeko albiste eta eskaintza berrien
   abisuak"), and `close` ("Itxi", the legacy `strings_base` value).
6. With the test credentials (invalid from 2026-11-23, renewed by the user on 2026-11-24: both test logins answer;
   the test server's `nodes/` answered 500 and its nodes had no content, so point `baseUrl` at it only for these
   checks): a real login from the member card
   landing back on the card, a real account's card and avatar, the QR code scanned by a phone camera (and by the
   legacy app's member check while it ships), and the inactive banner if a test account can be deactivated. U12:
   a real check of an active and an inactive member (test entity), a camera scan of a real card on a device (the
   emulators' virtual camera cannot be aimed at a code), and App Link verification with a release-signed build.
   U9: a real profile image upload (with a person and an entity), that the new image appears in the profile, the
   drawer and the card, whether the returned path changes on every upload (if it repeats, Coil shows the cached old
   image: add a cache key, design risk), whether the server accepts the 800 px JPEG at quality 100 (otherwise lower
   the quality first) and plain Base64 instead of the legacy 76-character lines.
7. Flaky U7 tests: `LoginContentUiTest.resetDialogAsksForTheEmail` on the Android 8.1 emulator (crashes inside the
   Compose test framework: "performMeasureAndLayout called during measure layout"; seen in U11 and U12, and in
   U9 it failed in each of three runs, twice alone, and its crash once stopped the whole suite at 71 tests), and
   `LoginViewModelTest.wrongPasswordShowsTheLegacyText` on the JVM (once in U12; `assertFalse(state.loading)` races
   with the state update; 5/5 alone). **Fixed 2026-11-25** (item 1: the ViewModel ran on real threads), as was
   `NavigationViewModelTest.appLanguageChangeWhileRunningResyncsInTheNewLanguage` (once on the JVM: it counted the
   requests before the start sync ended).
   On a real phone (Redmi Note 8T, Android 11, 1080 × 2340 at 440 dpi; U5, 2026-11-24), two U6 tests fail on every
   run, before U5 too: `OfferDetailContentUiTest.entityAndBannerTapsAreForwarded` (the entity tap is not received)
   and `titleBandFirstAndTheEntityIsALink` (the band is not above the entity); they pass on the emulators. In U17
   (2026-11-25) both passed on the phone in two full runs, while `resetDialogAsksForTheEmail` crashed there too (1
   of 2 full runs, 3 of 5 runs alone). **Cause found on iOS (2026-11-25, item 1)**: on a window where the banner
   pushes the entity off-screen, its clipped bounds are empty and the tap misses; the tests now scroll first. Still
   to confirm on the phone.
8. The legacy AppCompat dialogs use the system font (Roboto); `MesAlertDialog` uses SinkinSans in every migrated
   dialog. Seen in the U11 intro comparison; decide whether to switch the component to the system font. The U17
   push dialog measured on Android 8.1 adds the vertical spacing: the shared panel puts the button row about 19 dp
   higher, with 44 dp under it instead of AppCompat's 26 dp (same total height), and the body about 4–6 dp lower.
9. Every checkout from before U12 moves its two instance URLs from `shared/src/.../InstanceConfig.kt` to
   `instance.properties` (template `instance.properties.template`) and deletes the old file; the build says so.
10. Review the app's size before the parity release: measure the release app bundle per device (bundletool) and the
    share of each library (native libraries, ML Kit's bundled barcode model, Room's bundled SQLite, Compose, Ktor,
    Coil, fonts and images); enable R8 minification and resource shrinking for release; decide whether to keep
    EasyQRScan's bundled ML Kit (about 5–6 MB per device since U12) or move the scanner to zxing-cpp behind
    `QrScanner` (inventory 7.5); MapLibre's native engine (U5: +14.4 MB uncompressed on arm64, +41 MB on the
    universal debug APK; ship an App Bundle so each phone gets one ABI); compare with the legacy app's size.
11. Fix `AuthRepository.refreshAccount` (found while planning U10, 2026-11-24): it applies the profile to the account
    read *before* its request, so a write made while the request is in flight (U9's new profile image) is
    overwritten by that stale copy. Apply `withProfile` to the account as stored when the answer arrives, with an
    `AuthRepositoryTest` case that sets the image inside the `MockEngine` answer (`migrate-favourites` design D2).
12. U5 device checks still to do, by hand (accepted as follow-ups at the U5 review, 2026-11-24): a node
    change on the map, offline with cached tiles, TalkBack on the toggle and the bubble, Basque, the system dark
    mode. Offline is the riskiest: with entities synced but the map never opened online, the map style was never
    downloaded, so the map may show no markers and no error (spec `entities-map` "Map offline"). If so, fetch the
    style while online (or show the error) in a follow-up change. The x86 Android 8.1 emulators cannot run the map (no MapLibre x86 build): the device tests that compose
    the map need an arm or x86_64 device.
13. U15 device checks still to do, by hand: the onboarding in Basque (Android 11 phone: no per-app language), with
    TalkBack (the descriptions are UI-tested), and on Android 15 (insets) with the system dark mode (the app stays
    light). Also seen once at the U15 review (2026-11-24, the phone with 183 MB free): an ANR
    ("Input dispatching timed out") during a cold start, not reproduced; cold starts take about 4 s on that phone
    with or without U15 (home 4.2 s, node page 3.8 s, 33–76 skipped frames): profile the start with item 10.
14. U18 device checks still to do, by hand: TalkBack on the update banner (the polite announcement when it appears,
    and the close label), which a real Play update shows only on the internal testing track (item 2); until then a
    debug build with `AppUpdateRepository`'s debug skip removed locally can show it.
