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
- Shared components in `shared/ui/`: `AppScaffold` (with `snackbarHostState`), `TopBarTitle`, `LoadingIndicator`,
  `UnknownErrorView`, `SocialProfilesRow` (node and entity social profiles), `AppButton`, `AppDialog`, `UiError`,
  `UserMessage`, `icons/`. Theme in `theme/` (static `AppTheme`,
  light/dark), reproducing the legacy MES branding (colors, `font/`, logos) from `MES_Android/app/src/main/res`.

## Localization

- Locales: **Spanish (`es`, default `values/`) and Basque (`eu`, `values-eu/`)**, matching the
  legacy app. Every user-visible string goes in **both** files.
- Reuse the legacy string texts (`MES_Android/app/src/main/res/values*/strings.xml`) when porting a
  screen, so translations aren't lost. Keep the legacy key name where it's still meaningful.
- Locales are declared via `androidResources.localeFilters` in `:androidApp`.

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
- Work that must outlive a screen (changing node and its sync) runs in `NavigationViewModel`: an entry's
  ViewModel is cleared when the entry leaves the back stack. The entry receives it as a callback.
- A message that must outlive the screen that caused it (the login's "Welcome!", shown after the login entry has
  left the back stack) is a one-shot flag in the repository (`AuthRepository.justLoggedIn`), turned into a
  `UserMessage` by the screen that is shown next (`HomeViewModel`) and then cleared.
- Secrets (passwords) are never written to `SavedStateHandle`; the other form fields are.
- **Every form closes the software keyboard on submit**: its submit button and its keyboard action (`ImeAction`
  done / send / search…) go through `rememberSubmitAction(submit)` (`shared/ui/SubmitAction.kt`), which hides
  the keyboard and clears focus before submitting. Inside a dialog, build it in the dialog's content: a dialog
  has its own window, focus and keyboard. A UI test asserts the field is not focused after the submit
  (`assertIsNotFocused`).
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
  with neither), and run with `./gradlew :shared:connectedAndroidDeviceTest`.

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
checked (screenshots via `adb exec-out screencap -p > shot.png` when evidence is needed). Compare
behavior side by side with the legacy app when porting a screen.

### UI traps

Record each quirk that breaks naive verification as **symptom → cause → workaround**, dated, with
the environment it was verified against.

- **Basque UI but Spanish content** (2026-11-20, Android 15 emulator) → per-app locale read through
  `AppCompatDelegate` is empty without an `AppCompatActivity` → fixed in `AndroidLanguageProvider`
  (`LocaleManager` on 13+). To test Basque without touching the device language:
  `adb shell cmd locale set-app-locales net.mercadosocial.moneda --locales eu-ES` (empty `--locales ""` resets).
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
- **Planting legacy preferences** to test `LegacyDataMigration` on a debug build:
  `adb push file.xml /data/local/tmp/` then
  `adb shell run-as net.mercadosocial.moneda cp /data/local/tmp/file.xml shared_prefs/net.mercadosocial.moneda_preferences.xml`.

## Git Workflow

- Same as `backend-standards.md`
