# Frontend Standards — Compose Multiplatform UI

The "frontend" of MES Mobile App is the **presentation layer in `:shared`**: ViewModels,
Compose Multiplatform screens, navigation, theme and resources, shared by Android and iOS.
There is no web frontend.

> **Binding source:** `docs/architecture/04-presentation-layer.md` (and `06-conventions.md`,
> `07-golden-feature.md`). This file summarises it; when they disagree, `docs/architecture/` wins.

## Stack

- UI: Compose Multiplatform + **Material 3 only** (`compose.material3`), `material-icons-extended`
- Routing: Navigation 3 (`org.jetbrains.androidx.navigation3:navigation3-ui`): `@Serializable` `Routes : NavKey`
  registered in `navSavedStateConfiguration`, app-owned back stack rendered by one `NavDisplay`, one entry
  provider per feature in `features/<feature>/ui/navigation.kt`, deep links parsed into a back stack
- State management: `androidx.lifecycle` ViewModel + `StateFlow` (`collectAsStateWithLifecycle()`)
- DI in UI: `koinViewModel()` / `koinViewModel(parameters = { parametersOf(id) })`
- Images: Coil 3 (`coil-compose`, `coil-network-ktor3`) — replaces legacy Picasso
- Resources: Compose Multiplatform resources (`composeResources/values*/strings.xml`, `drawable/`, `font/`)
- API client: none in UI — ViewModels call repositories / use cases (see `backend-standards.md`)

## Component Patterns

- `XScreen(viewModel = koinViewModel(), onXClick, onBack)` is the stateful entry point. It
  **never receives the back stack**, collects flows with `collectAsStateWithLifecycle()` and
  wraps content in `AppScaffold`.
- Sub-views are stateless composables (plain data + lambdas) in the same file or `XViews.kt` /
  `views/`. Only stateless composables get `@Preview`s, fed from `util/preview_demo_data/<feature>.kt`.
- ViewModel: exactly one `state: StateFlow<UiState>` (nested `data class` with defaults), optional
  `action: StateFlow<UiAction>` + compare-and-clear `onActionDone(handled)`. List and detail screens
  are reactive (`combine`/`map(...).stateIn(viewModelScope, WhileSubscribed(5000), initial)`; a detail
  holds `x: X?` until loaded, not `emptyX()`); forms use a `MutableStateFlow` loaded in `init`.
  Public functions are named after UI events (`onSearch`, `onSaveClick`).
- Navigation-like effects (close, navigate after a result, open link) are `UiAction`s consumed **inside
  `LaunchedEffect(action)`**, never in composition. Snackbars, alerts and validation messages are a
  `messages: List<UserMessage>` queue in `UiState`, removed with `onMessageShown(id)`.
- Links open with `LocalUriHandler`; `App()` provides the in-app browser for web links (doc 05). Call
  `uriHandler.tryOpenUri(url)` and, when it returns `false`, queue the `no_app_to_open_link` message (never let
  `openUri` throw into composition). Back interception (unsaved forms, an open drawer) uses `AppBackHandler`.
- Errors are `UiError` (`Message` for server text, `Resource` for our localized strings), rendered with `asString()`.
- Shared components in `shared/ui/`: `AppScaffold` (with `snackbarHostState`), `TopBarTitle`, `LoadingIndicator`
  (draws `MesProgress`), `UnknownErrorView`, `SocialProfilesRow` (drawer social profiles), `HtmlText`, `UiError`,
  `UserMessage` (with a `MessageKind`). Theme in `theme/`: a static, **light-only** `AppTheme` with the legacy
  palette (`MesColors`) and fonts (`MesFonts`, legacy sizes mapped to Material roles).
- **Legacy UI parity**: every migrated screen replicates its legacy XML layout (structure, sizes, colours, fonts,
  icons). Read `docs/architecture/09-legacy-ui.md` first: it maps each legacy style to a token or component and
  records the UX fixes. Use the legacy components in `shared/ui/legacy/` (`MesButton`, `CircleIconButton`,
  `MesTitleBand`, `SectionBanner`, `greenGradientBackground`, `WhiteCard`, `FramedCard`, `UnderlinedTextField`,
  `BoxedTextField`, `LegacySwitch`, `MesProgress`, `MesAlertDialog`, `MesDialogPanel`, `MesDialogButton`, `MesTopBar`, `NodeButton`,
  `MesSnackbarHost`); a raw Material component is only used where none exists, styled with the tokens. Minor
  legacy UX/accessibility problems are fixed keeping the look and recorded in doc 09; important ones go to the
  user. No dark theme until it is decided.

## Localization

- Locales: **Spanish (`es`, default `values/`) and Basque (`eu`, `values-eu/`)**, matching the
  legacy app. Every user-visible string goes in **both** files.
- Reuse the legacy string texts (`MES_Android/app/src/main/res/values*/strings.xml`) when porting a
  screen, so translations aren't lost. Keep the legacy key name where it's still meaningful.
- Locales are declared via `androidResources.localeFilters` in `:androidApp`, and listed for Android 13+'s per-app
  language setting in `androidApp/src/main/res/xml/locales_config.xml` (and `CFBundleLocalizations` on iOS). Keep
  both in sync with `SUPPORTED_LANGUAGES`.
- The app language can change while the app runs: from the drawer's dialog (`NavigationViewModel.onLanguageSelected`,
  which syncs at once) or from the system (synced on resume). Android recreates the activity; iOS rebuilds the
  composition under `key(language)` in `MainViewController`, which resets the back stack to its start route. So
  resolve strings in the UI (`UiError.Resource`, `stringResource`/`getString`), never store resolved text in a
  ViewModel or repository, and never put that `key` in common `App()`: on Android it would reset the saved back
  stack just before the recreation saves it.

## Large screens

The legacy app supports tablets/totems (`values-sw600dp`, issue #181). Screens must not break on
wide windows; use window size classes when a layout needs to adapt.

## Data Fetching

- The UI never calls the network directly. It observes repository `Flow`s (local storage) and
  triggers `sync*()` / mutations through the ViewModel.
- Every data-backed screen handles **loading**, **error** (`UiError` + retry where useful) and
  **empty** states.
- Pull-to-refresh (legacy `SwipeRefreshLayout`) maps to Material 3 `PullToRefreshBox` calling a sync.
- A list whose data comes from the app-wide sync combines its repository `Flow` with
  `RefreshAllDataUseCase.syncStateFlow`: loading and error replace the content **only while nothing is
  stored**; stored data is always shown. A list that merges several synced contents applies this to what it lists
  (after its own filters, such as "current offers only"), and shows the failure of any of its contents
  (pattern: `HighlightedViewModel`; the merge rule is a pure domain function, `mergeHighlighted`).
- A legacy AppCompat **single-choice list dialog** (`setSingleChoiceItems`, no title or buttons) is a `Dialog`
  (`usePlatformDefaultWidth = false`) with a white 2 dp-corner surface 26 dp from each side and 8 dp list padding.
  Each 48 dp row is `selectable(role = Role.RadioButton)` around a `RadioButton(onClick = null)` (24 dp in, the label
  24 dp after it, the system font 18 sp `#212121`), inside a `selectableGroup()`. The surface gets a `paneTitle`,
  since the legacy dialog had no title to announce. Keep the stateless panel `internal` for UI tests. Pattern:
  `LanguageDialog`.
- A dialog that can open over any screen (a deep link's result) is a **dialog entry** of the back stack
  (`DialogSceneStrategy`, doc 04 "Dialog entries") drawn with `MesDialogPanel`, never a `MesAlertDialog` (its scene
  already is a window). Steps that lead to it (a scanner, a form dialog) replace themselves with it, so closing it
  returns to where the user started. Pattern: `memberCheckEntries`.
- The camera QR scanner is `shared/ui/QrScanner(onCode)` (EasyQRScan, permission handling included): `onCode`
  returns true to stop. A screen using it parses each code in its ViewModel and reports a rejected code once per
  distinct value (the camera reads the same code many times a second). Pattern: `MemberScannerViewModel`.
- **Runtime permissions** (moko-permissions): the screen owns the controller (`rememberPermissionsControllerFactory`,
  `BindEffect`), reads the state when the user acts and passes it to the ViewModel; the ViewModel decides (ask,
  explain, fall back) through a `UiAction` or a dialog, and the screen reports the system's answer back. Map
  Android's `NotGranted` to "not asked yet" (it may mean "refused for good": the request then fails at once without
  a prompt). Every branch is a ViewModel test (doc 05; pattern: `ProfileViewModel`).
- **Camera and photo picker** (FileKit): `rememberCameraPickerLauncher` / `rememberFilePickerLauncher(FileKitType.Image)`
  in the screen; read the bytes there (`readBytes()`, on IO) and hand them to the ViewModel; a picker error or an
  unreadable file is a `UserMessage`, never the exception's text. Give the camera a fixed `destinationFile` in the
  cache and delete it after reading (FileKit's `delete()` cannot remove the FileProvider URI it returns). Pattern:
  `ProfileScreen`.
- **Maps** (MapLibre Compose, doc 01): the ViewModel puts the instance style URL (`MapStyle`, injected) in its state.
  What the map places, where the camera goes and a key of the shown ids are pure domain functions tested on the host
  (pattern: `features/entities/domain/EntitiesMap.kt`). The camera is fitted only when that key changes (the last
  fitted key in `rememberSaveable`; `rememberMapState` saves the camera itself), so a recomposition or a return from a
  detail keeps the user's camera. A list/map toggle lives in `SavedStateHandle`. While loading or on an error the map
  stays composed and the indicator or error view is drawn over it: a map that leaves composition loses its camera.
  Symbol-layer text uses a font read from the loaded style, never the library default (UI traps). Pattern:
  `EntitiesMapView.kt`.
- **Pagers** (legacy `ViewPager`): Foundation's `HorizontalPager`; the current page is screen state
  (`rememberPagerState`), not ViewModel state. A legacy `PageTransformer` becomes a `graphicsLayer` on the transformed
  view with `offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction` (the legacy `position`
  with the opposite sign) and the page width from the pager's `onSizeChanged`. Overlays shown on some pages (a logo, a
  "next" button) sit over the pager in a `Box`, decided by a pure function of the page tested on the host. Pattern:
  `OnboardingContent`.
- A column that must be **centred while it fits and scroll past that** cannot use `verticalScroll` +
  `Arrangement.Center` (the scroll measures its content with no maximum height): wrap it in `BoxWithConstraints` and
  give the scrolled column `heightIn(min = maxHeight)`. Pattern: `IntroStartPage`.
- A `UiAction` that opens something needing localized text (a `mailto:` subject and body) carries the data
  (address, member id); the screen builds the text with `getString` and opens it with `tryOpenUri`, reporting a
  failure back (`onLinkNotOpened`). Patterns: `OpenBenefitMail`, `OpenDeletionMail`.
- Work that must outlive a screen (changing node and its sync) runs in `NavigationViewModel`: an entry's
  ViewModel is cleared when the entry leaves the back stack. The entry receives it as a callback.
- A message that must outlive the screen that caused it (the login's "Welcome!", shown after the login entry has
  left the back stack) is a one-shot flag in the repository (`AuthRepository.justLoggedIn`), turned into a
  `UserMessage` by the screen that is shown next (`HomeViewModel`) and then cleared.
- Secrets (passwords) are never written to `SavedStateHandle`; the other form fields are.
- **Every form closes the software keyboard on submit**: its submit button and its keyboard action (`ImeAction`
  done / send / search…) go through `rememberSubmitAction(focusSink, submit)` (`shared/ui/SubmitAction.kt`),
  which hides the keyboard and moves the focus to the form's `SubmitFocusSink(focusSink)` (an invisible
  target hidden from screen readers) before submitting. Moving the focus, not clearing it: see the API ≤ 27
  trap below. Inside a dialog, build both in the dialog's content: a dialog has its own window, focus and
  keyboard. A UI test asserts the field is not focused after the submit (`assertIsNotFocused`), run on
  Android 8.1 as well as 15.
- A form that clears its own loading state shows the outcome only after `loading` is false, so no state carries
  both (device timing shows the intermediate states the JVM conflates).
- A filter with server-side criteria (text search, categories) shows a one-shot request's result in the server's
  order and never stores it; criteria the stored rows can answer are applied on the device, after the server
  ones, so a filter with only those works offline (pattern: `EntitiesViewModel`). The applied filter lives in
  `SavedStateHandle` (JSON), and a retry repeats the same request.
- Remote images use Coil 3 `AsyncImage`; the singleton `ImageLoader` with `KtorNetworkFetcherFactory` is set
  once in `App()`.
- A detail of synced content reads the stored row by id (`observeX(id): Flow<X?>`), so it opens offline and follows
  syncs; `null` once loaded means "not available" (removed by a sync), shown with `UnknownErrorView` and no retry
  (patterns: `NewsDetailViewModel`, `EntityDetailViewModel`, `OfferDetailViewModel`). Date rules that depend on
  "today" take the injected `kotlin.time.Clock`, so tests fix the date. Put the screen's state switch (loading /
  not available / content) in a stateless `XBody(state, actions)`, so a UI test covers "not available" without a
  ViewModel (pattern: `OfferDetailBody`).
- API HTML is rendered with `htmlToAnnotatedString` (`be.digitalia.compose.htmlconverter`, a pure-Kotlin parser, so
  the same on Android and iOS). Pass `linkInteractionListener` and open the URL with `tryOpenUri`: the default
  handling calls `openUri`, which throws when no app opens a `mailto:`. Use `shared/ui/HtmlText(html, onOpenLink)`,
  which does both.

## Testing

- ViewModel tests in `commonTest` (`kotlin-test`, `kotlinx-coroutines-test`, Turbine; real
  repositories over `MockEngine` + fake DAOs): state transitions, error mapping, messages, action
  emission and `onActionDone(handled)`. `parseDeepLink` is tested too.
- Compose UI tests (`runComposeUiTest`, `org.jetbrains.compose.ui:ui-test`) live in `shared/src/composeUiTest/kotlin`,
  compiled into the device and iOS test source sets only (doc 06). They drive a stateless `XContent(state, actions)`
  with a hand-built state, find nodes by visible text or content description (a `testTag` constant only for nodes
  with neither), and run with `./gradlew :shared:connectedAndroidDeviceTest`. A text field without a label or
  placeholder is found with `onNode(hasSetTextAction())`: a tag on `BoxedTextField` sits on its outer box, which
  cannot take text input. What a node shows but no text or
  description exposes (what a QR code encodes) goes in a custom `SemanticsPropertyKey` asserted with
  `SemanticsMatcher.expectValue` (pattern: `MemberCardQrTextKey`); screen readers do not read custom keys.
- Run one device-test class with `-Pandroid.testInstrumentationRunnerArguments.class=<fully.qualified.Class>`: a
  comma-separated list ran only the first class (2026-11-23). On a device that must keep the test package installed
  (MIUI, UI traps): `adb install -r -t shared/build/outputs/apk/androidTest/shared-androidTest.apk`, then
  `adb shell am instrument -w [-e class <Class>] net.mercadosocial.moneda.shared.test/androidx.test.runner.AndroidJUnitRunner`.
- The Android back key cannot be sent from a common UI test: put the decision (which page back goes to, or null to
  let the system leave) in a pure function tested on the host, wire it with `AppBackHandler`, and check the key by hand
  on a device (pattern: `onboardingBackTarget`).
- Compose Multiplatform's ui-test lacks Android's `assertTouchHeightIsAtLeast` / `assertTouchWidthIsAtLeast`: check
  `fetchSemanticsNode().touchBoundsInRoot` against `48.dp.toPx()` instead (pattern: `AppUpdateBannerUiTest`).
- A common UI test cannot switch the resources to Basque. For an Android-only capture, `Locale.setDefault` before
  `setContent` (restored after) does switch Compose resources; a `LocalConfiguration` with another locale does not
  (2026-11-25, CMP 1.12.1).
- An intent the app sends to another app (a store page) is checked in a device test without espresso-intents:
  `instrumentation.addMonitor(IntentFilter(…), null, true)` blocks the launch and counts `hits`.
- A composable that wraps a native view needing the main thread (the MapLibre map) is UI-tested in inspection mode:
  `CompositionLocalProvider(LocalInspectionMode provides true)` makes it draw its placeholder, so the test covers
  the composables around it (pattern: `EntitiesMapUiTest`); the view itself is checked by hand on a device.

## Build and Type Checking

Before committing UI changes:

```bash
./gradlew :androidApp:assembleDebug          # Android compiles
./gradlew :shared:testAndroidHostTest        # shared tests (JVM)
./gradlew :shared:iosSimulatorArm64Test      # shared tests (iOS) — macOS only
```

## UI Verification

`/ui-verify` (Playwright, headless Chromium) **does not apply**: this is a native mobile app.
UI verification is done on an **Android emulator** (and an iOS simulator when the change targets
iOS): install with `./gradlew :androidApp:installDebug`, exercise the flow, and record what was
checked (screenshots via `adb exec-out screencap -p > shot.png` when evidence is needed). When porting a
screen, compare it **visually** with the legacy app: screenshots of both side by side, every difference a
recorded fix or a user decision (doc 09, "Capturing the legacy app"), and its behaviour.

### UI traps

Record each quirk that breaks naive verification as **symptom → cause → workaround**, dated, with
the environment it was verified against.

- **Basque UI but Spanish content** (2026-11-20, Android 15 emulator) → per-app locale read through
  `AppCompatDelegate` is empty without an `AppCompatActivity` → fixed in `AndroidLanguageProvider`
  (`LocaleManager` on 13+).
- **The language "does not change" on Android 13+ in a device test** (2026-11-24, Android 15 emulator; fine on
  Android 11) → `AppCompatDelegate.setApplicationLocales` reaches `LocaleManager` only through a live
  `AppCompatActivity`'s delegate, and does nothing without one → `AndroidLanguageProvider.setLanguage` calls
  `LocaleManager` directly on 13+. To check the language a debug build stored: `cmd locale get-app-locales <package>`
  (13+), or `run-as <package> cat files/androidx.appcompat.app.AppCompatDelegate.application_locales_record_file`
  (below 13). The debug `Http` log shows each request URL but not the `Accept-Language` header, so read the
  content language from `last_content_scope` in `mes_settings.xml`. To test Basque without touching the device language:
  `adb shell cmd locale set-app-locales net.mercadosocial.moneda --locales eu-ES` (empty `--locales ""` resets;
  restart the app before stopping the emulator, or the reset may not persist: seen 2026-11-23 on Android 15).
- **Tapping by text hits the wrong node** (2026-11-20) → `uiautomator dump` text of an HTML description can
  contain a button's label → match the exact label, not a substring.
- **Drawer open on every start** (2026-11-20, Android 15 and 8.1) → `ModalNavigationDrawer` whose
  `drawerContent` is empty while data loads measures a 0-wide drawer, so "closed" is on screen → always render
  a `ModalDrawerSheet` (empty until the data arrives).
- **Screen keeps its old state after `replaceAll` to the same route** (2026-11-20) → a `data object` route is
  the same entry key, so Navigation 3 keeps the entry, its ViewModel and saved state → reset what must change
  in the ViewModel (e.g. on a node-id change), not by "re-adding" the route.
- **Links leave the app on a fresh emulator** (2026-11-20, Google APIs images) → Chrome shows its first-run
  screen before the first Custom Tab ("Use without an account"), and verified app links (YouTube) open the
  installed app instead of the tab. Both are expected; check the launching intent with
  `adb logcat -d | grep "START u0"`.
- **Every list looks janky in `gfxinfo`** (2026-11-21, Android 15 and 8.1 emulators) → the emulators render with
  SwiftShader (software GL): about 90% janky frames even on the simple news list → frame metrics on these
  emulators say nothing about a list; check smoothness on real hardware.
- **Typing into a Compose text field** (2026-11-21) → `adb shell input text pan` types into the focused field and
  `adb shell input keyevent 66` sends the IME action (e.g. "Search").
- **A legacy PNG comes out too small** (2026-11-23, Android 15 and 8.1) → Compose Resources draws an unsized
  raster image at its pixel size, ignoring its `drawable-<density>` folder → give every PNG an explicit dp size
  (legacy px ÷ density factor), e.g. `Modifier.width(288.dp).aspectRatio(w / h)`.
- **A closed drawer's items still "exist" in UI tests** (2026-11-23) → `ModalNavigationDrawer` keeps its sheet
  composed off screen → assert `assertIsNotDisplayed()`, not `assertDoesNotExist()`.
- **`hasAnyDescendant(hasText(…))` finds no clickable row** (2026-11-23) → a clickable row merges its texts into
  one node in the merged tree → match `hasClickAction() and hasText(title, substring = true)`.
- **`captureToImage()` on a node fails** (2026-11-23, Android 8.1 emulator: "Failed to capture a node to bitmap")
  → capture `onRoot()` once and read the pixel at the node's `getBoundsInRoot()` (converted with `density`).
- **The app is gone after the device tests** (2026-11-23) → `connectedAndroidDeviceTest` uninstalls the app it
  installed → run `installDebug` again before checking screens by hand.
- **"Keyboard closes" UI tests fail on Android 8.1 only** (2026-11-23, API 27; pass on 15) → on API ≤ 27,
  `clearFocus()` makes the view system re-focus the first focusable view, so a text field is focused again,
  though the keyboard stays closed (`dumpsys input_method` → `mInputShown=false`) → move the focus to a
  non-text target instead: `rememberSubmitAction` requests the form's `SubmitFocusSink`.
- **Every legacy text block comes out a few dp shorter** (2026-11-23, Android 8.1) → Compose trims a single
  line to the font (`LineHeightStyle.Trim.Both` by default), while Android pads it to the glyph box
  (`includeFontPadding`); and SinkinSans' natural line is 1.0 em, not 1.2 → the theme's SinkinSans styles use
  `lineHeight = size + 5` with `Trim.None` (doc 09, "Line height"). A one-off text with its own `lineHeight`
  needs the same.
- **A centred legacy card comes out a few dp short and off-centre** (2026-11-24, Android 11 phone, the intro's card)
  → the theme's `size + 5` line height still leaves a single SinkinSans line about 4 dp (17 sp) and a 15 sp block about
  3 dp shorter than Android's `includeFontPadding` → where a container's size or centring is compared, add the missing
  vertical padding to its texts (2 dp for a 17 sp title, 1.5 dp for a 15 sp block) and re-measure.
- **uiautomator says `selected="false"` on a selected Compose node** (2026-11-24) → the dump does not read Compose's
  `selected` semantics → verify a selection from a screenshot or a UI test (`assertIsSelected`).
- **A legacy screen that only shows on a clean install** (2026-11-24, the legacy intro) → instead of `pm clear`, back up
  the legacy debug app's `shared_prefs/<package>_preferences.xml` through `run-as`, remove only the flag's line, push it
  back with the app stopped, capture, and restore the backup (check it with `md5sum`). The same works for the new app's
  `mes_settings.xml`. Ask the user first: it changes app data on the device.
- **Material components are bigger than their AppCompat originals** (2026-11-23) → `TopAppBar` 64 dp (legacy
  56), `OutlinedTextField` 56 dp (legacy `EditText` about 42), `AlertDialog` wraps its content (legacy: the
  screen less 26 dp each side) → use the `shared/ui/legacy` components, which set the legacy sizes, and measure
  any new one against the legacy capture.
- **The emulator camera cannot be aimed at a QR code** (2026-11-24, Android 15 and 8.1, `virtualscene` back camera)
  → `adb emu virtualscene-image wall|table <png>` sets the scene's posters, but they are not in the camera's view
  and neither `adb emu rotate` nor the sensor commands move it → check the scanner's permission flow and preview on
  the emulator; an actual decode needs a real device. Test the parsing of codes with host tests.
- **App crashes opening an entry whose ViewModel gets a `null` parameter** (2026-11-24) → Koin cannot inject a null
  parameter (`NoDefinitionFoundException … java.lang.String`) → pass non-null values (blank for "missing"), and take
  several same-typed parameters by position: `viewModel { (a: String, b: String) -> X(a, b, get()) }`, pinned by a
  test that resolves the real module with `parametersOf`.
- **A row's size in a UI test is a few dp short** (2026-11-25) → a `semantics { }` placed after `padding` gets the
  padded-in bounds (48 instead of 50 dp) → put the semantics modifier before the padding when a test measures the
  node, and compare dp on dense phones with a 0.5 dp tolerance (2.75 density rounds by 0.2 dp).
- **A test that reads a ViewModel's first state fails on a device only** (2026-11-24) → the device answered the
  fake request before the assertion → assert the final state with Turbine, not `state.value` right after creation.
- **A MapLibre layer's whole source is invisible** (2026-11-24, Android 11 phone, OpenFreeMap) → a `SymbolLayer`
  without `textFont` asks the tile server for the library's default font, which it lacks (404), and the failure stops
  every layer of that GeoJSON source from rendering, markers included → read the font from the loaded style
  (`clusterCountFont` over `style.layers`' `text-font`, after `StyleLoadState.Ready`) and draw text layers only once
  it is known.
- **"Map state must be used from the main thread" in a UI test** (2026-11-24) → under `runComposeUiTest` MapLibre's
  effects run off the main thread → test the screen in inspection mode (Testing).
- **The map cannot run on the Android 8.1 emulators** (2026-11-24) → MapLibre ships no 32-bit x86 native library →
  check the map on an arm device or an x86_64 emulator; device tests that start the map engine need one too.
- **Device tests cannot install, or hang, on a MIUI phone** (2026-11-24, Redmi Note 8T, Android 11) →
  `INSTALL_FAILED_USER_RESTRICTED` for a new package until "Install via USB" is allowed in the developer options; the
  run then hangs with no test started until the test package may "display pop-up windows while running in the
  background" (appop `MIUIOP(10021)`); `connectedAndroidDeviceTest` uninstalls the test package, and the grant with
  it → the user allows both once; keep the test package installed and run it with `am instrument` (Testing).
- **Planting legacy preferences** to test `LegacyDataMigration` on a debug build:
  `adb push file.xml /data/local/tmp/` then
  `adb shell run-as net.mercadosocial.moneda cp /data/local/tmp/file.xml shared_prefs/net.mercadosocial.moneda_preferences.xml`.
  The same trick shows a **logged-in screen without credentials** (2026-11-23): plant the synthetic legacy session
  (`LEGACY_USER_DATA_PERSON_JSON`, XML-escaped) and `current_node` on a cleared install, turn the network off
  (`adb shell svc wifi disable; svc data disable`) and launch: the fake token is never sent. Turning the network
  back on while the app runs gets a 401 and ends that session, as designed.
- **The legacy app crashes at start when offline with a planted session** (2026-11-24, legacy 4.8.0 debug, Android
  8.1: `UserInteractor.getPersonProfile` toasts on a null view) → to capture its logged-in screens, keep the network
  "connected" but dead: `adb shell settings put global http_proxy 127.0.0.1:1` (every request fails, the fake token
  never leaves the device); undo with `settings delete global http_proxy`. Its drawer hides the account header unless
  the node has `self_register_allowed` (and the card tab needs `member_card_enabled`): set them in the planted copy of
  `current_node`. The new app does the same, so plant the same node in both.
- **A revoked permission is not "never asked"** (2026-11-24, Android 15 and 8.1) → `pm revoke` kills the app and
  keeps the `USER_FIXED` flag of a permanent refusal, so the next request fails without a prompt → reset with
  `adb shell pm clear-permission-flags <package> android.permission.CAMERA user-set user-fixed`.
- **The first camera capture comes back empty on Android 8.1** (2026-11-24, the emulator's `com.android.camera2`)
  → its first-run screens (location, "Siguiente") reopen it in normal mode and drop the capture request → finish
  the first run, go back and launch the camera again; the second capture returns the photo.
- **Checking a `mailto:` when the mail app has no account** (2026-11-24, Gmail on the emulators) → Gmail opens its
  welcome tour, not the compose screen → read the delivered link with
  `adb shell dumpsys activity activities | grep -o "dat=mailto[^ }]*"` (it shows the full subject and body).
- **A QR code to check** (2026-11-23) → decode the screenshot instead of trusting the preview: OpenCV's
  `cv2.QRCodeDetector().detectAndDecode` in a scratch venv (`pip install opencv-python-headless`). QRose draws no
  quiet zone; keep a white margin around the code (doc 09).

## Git Workflow

- Same as `backend-standards.md`
