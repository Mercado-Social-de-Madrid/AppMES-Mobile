# 04 — Presentation layer

## ViewModels

Every ViewModel extends `androidx.lifecycle.ViewModel`, lives next to its screen, and receives
runtime arguments (ids, flags) as **leading constructor parameters**, followed by injected
dependencies.

### State

Exactly one public `state: StateFlow<UiState>`. `UiState` is a nested `data class` with defaults.

Choose the construction style by data source:

**A. Reactive (lists, details, anything observed from Room or Settings)**: derive the state with
`combine`/`map` + `stateIn`. Work starts when the screen starts collecting, not in `init`.

```kotlin
class ProductsViewModel(
    productsRepository: ProductsRepository,
) : ViewModel() {

    private val _filterState = MutableStateFlow(FilterState())
    val filterState: StateFlow<FilterState> = _filterState.asStateFlow()

    val state: StateFlow<UiState> =
        combine(productsRepository.products, filterState) { products, filter ->
            UiState(
                searchText = filter.text,
                products = products.filter { !filter.isActivated || it.matchesAny(filter.text, Product::name) },
            )
        }.stateIn(
            viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UiState(loading = true),
        )

    data class UiState(
        val loading: Boolean = false,
        val searchText: String = "",
        val products: List<Product> = emptyList(),
        val error: UiError? = null,
    )

    data class FilterState(val text: String = "", val visible: Boolean = false) {
        val isActivated: Boolean get() = text.isNotBlank()
    }

    fun onSearch(text: String) = _filterState.update { it.copy(text = text) }
}
```

A detail screen observes its item, so a sync running in the background updates it. Until it is loaded
the item is `null` (not an `emptyX()` placeholder), which keeps "loading" and "not found" apart:

```kotlin
class ProductDetailViewModel(
    private val id: Int,
    productsRepository: ProductsRepository,
) : ViewModel() {

    val state: StateFlow<UiState> =
        productsRepository.observeProduct(id)
            .map { product -> UiState(loading = false, product = product) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    data class UiState(
        val loading: Boolean = false,
        val product: Product? = null,
    ) {
        val notFound: Boolean get() = !loading && product == null
    }
}
```

**B. Imperative (forms, wizards, one-shot loads from the network)**: a `MutableStateFlow` loaded once in
`init`. Edits made by the user live in this state, so it must not be reloaded on re-subscription.

```kotlin
class EditProfileViewModel(
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    data class UiState(
        val loading: Boolean = true,
        val saving: Boolean = false,
        val form: ProfileForm? = null,
        val fieldErrors: Map<String, List<String>> = emptyMap(),
        val messages: List<UserMessage> = emptyList(),
    )

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val profile = profileRepository.getProfile()
        _state.update { it.copy(loading = false, form = profile?.toForm()) }
    }
}
```

- Secondary state that the screen needs separately (e.g. a search bar's `FilterState`) may be a
  second `StateFlow`, but the main data always goes through `state`.
- Public functions are named after UI events: `onSearch`, `onXClick`, `onSaveClick`, `onToggleX`.
- Use `_state.update { }`, not `_state.value = ...`, when the new state depends on the old one.

### Errors in the UI: `UiError`

Shared type in `shared/ui/UiError.kt`. It is the "server text or localized resource" type, and is also
used as the text of informational messages (`UserMessage`, below).

```kotlin
sealed interface UiError {
    data class Message(val text: String) : UiError              // server-provided message
    data class Resource(val res: StringResource) : UiError      // our own localized message
}

fun ApiResult<*>.toUiError(): UiError? = when (this) {
    is ApiResult.Success -> null
    is ApiResult.Error ->
        if (message.isNotBlank()) UiError.Message(message) else UiError.Resource(Res.string.error_unexpected)
    is ApiResult.NetworkError -> UiError.Resource(Res.string.error_no_connection)
    is ApiResult.UnexpectedError -> UiError.Resource(Res.string.error_unexpected)
}

@Composable
fun UiError.asString(): String = when (this) {
    is UiError.Message -> text
    is UiError.Resource -> stringResource(res)
}
```

Forms show `ApiResult.Error.fieldErrors` next to each field, and the rest as a message.

### User messages (snackbars, alerts, validation): a queue in `UiState`

Messages are **state**: a list in `UiState`, each with an id. The screen shows the first one and tells the
ViewModel when it has been shown. Nothing is lost when the screen is not visible, and two equal messages
in a row are both shown.

```kotlin
// shared/ui/UserMessage.kt
data class UserMessage(
    val text: UiError,
    val id: Long = Random.nextLong(),
)
```

Mutation pattern in a ViewModel:

```kotlin
fun onSaveClick() {
    val form = _state.value.form ?: return
    if (form.email.isBlank()) {
        _state.update { it.copy(messages = it.messages + UserMessage(UiError.Resource(Res.string.email_required))) }
        return
    }
    viewModelScope.launch {
        _state.update { it.copy(saving = true, fieldErrors = emptyMap()) }
        when (val result = profileRepository.updateProfile(form)) {
            is ApiResult.Success -> {
                _state.update { it.copy(saving = false) }
                _action.value = UiAction.Close
            }
            is ApiResult.Failure -> _state.update {
                it.copy(
                    saving = false,
                    fieldErrors = (result as? ApiResult.Error)?.fieldErrors.orEmpty(),
                    messages = it.messages + listOfNotNull(result.toUiError()?.let(::UserMessage)),
                )
            }
        }
    }
}

fun onMessageShown(id: Long) = _state.update { it.copy(messages = it.messages.filterNot { m -> m.id == id }) }
```

The screen:

```kotlin
val snackbarHostState = remember { SnackbarHostState() }
state.messages.firstOrNull()?.let { message ->
    val text = message.text.asString()
    LaunchedEffect(message.id) {
        snackbarHostState.showSnackbar(text)
        viewModel.onMessageShown(message.id)
    }
}
```

In a reactive ViewModel (style A), keep the queue in its own `MutableStateFlow<List<UserMessage>>` and
`combine` it into `state`.

### Navigation-like actions: `UiAction`

Closing the screen, navigating after a result, opening a link: these are modelled as state and consumed
by the screen. They are cleared with **compare-and-clear**, so handling one action can never erase a newer
one.

```kotlin
private val _action = MutableStateFlow<UiAction>(UiAction.None)
val action: StateFlow<UiAction> = _action.asStateFlow()

sealed interface UiAction {
    data object None : UiAction
    data class OpenLink(val url: String) : UiAction
    data object Close : UiAction
}

fun onActionDone(handled: UiAction) {
    _action.compareAndSet(handled, UiAction.None)
}
```

The screen reacts inside a `LaunchedEffect` (never directly in composition) and passes back the action it
handled:

```kotlin
val action by viewModel.action.collectAsStateWithLifecycle()
val uriHandler = LocalUriHandler.current
LaunchedEffect(action) {
    val handled = action
    when (handled) {
        is UiAction.OpenLink -> uriHandler.openUri(handled.url)
        UiAction.Close -> onBack()
        UiAction.None -> return@LaunchedEffect
    }
    viewModel.onActionDone(handled)
}
```

Messages for the user always go in the `messages` queue, never in `UiAction`.

### Analytics

If analytics are enabled, the ViewModel calls `analyticsManager.trackScreenView(...)` in `init`
and `trackEvent(...)` in its event handlers. Screens never call it.

---

## Screens

```kotlin
@Composable
fun ProductsScreen(
    viewModel: ProductsViewModel = koinViewModel(),
    onProductClick: (Product) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.products)) },
        onBack = onBack,
    ) { padding ->
        when {
            state.loading -> LoadingIndicator(enabled = true, modifier = Modifier.fillMaxSize().padding(padding))
            state.error != null -> UnknownErrorView(state.error!!.asString())
            else -> ProductsList(products = state.products, onProductClick = onProductClick, modifier = Modifier.padding(padding))
        }
    }
}
```

- `XScreen` is the **stateful** entry point. It takes `viewModel` as its first parameter with a
  `koinViewModel()` default, then navigation callbacks. It never takes the back stack or a `NavController`.
- It collects flows with `collectAsStateWithLifecycle()` and wraps its content in `AppScaffold`.
- Larger UI pieces are **stateless** composables that take plain data and lambdas. They go in the
  same file, or in `XViews.kt` / `views/` when the file grows. Only stateless composables get `@Preview`s.
- Previews use sample objects from `util/preview_demo_data/<feature>.kt`
  (`val product1 = Product.emptyProduct().copy(name = "...")`).
- User-visible text always comes from `stringResource(Res.string.x)`. Strings that must be
  resolved in a ViewModel are passed around as `StringResource`.
- Web links open with Compose's `LocalUriHandler`; no platform service is needed for that.
- An entry whose screen can be the root of the back stack passes `onBack = if (backStack.size > 1) {...} else null`,
  so no back arrow is shown at the root.
- A screen that must intercept the back gesture (e.g. a form with unsaved changes) uses `AppBackHandler`
  (doc 05). Ordinary back navigation is handled by `NavDisplay`.
- Use Material 3 components only (see doc 08).
- A side panel of filters (legacy end-side drawers) slides in from the end as the legacy one: two
  `AnimatedVisibility` (a 60 % black scrim that closes it on tap, and the white panel with
  `slideInHorizontally`), an `AppBackHandler` while visible, and the legacy start margin (94 dp: the layout's
  30 dp plus `DrawerLayout`'s 64 dp minimum). Material 3 has no end-side modal drawer, and mirroring the start
  drawer through the layout direction breaks RTL. On the home screen it is a `HomeTabSpec.overlay`, so it opens
  below the toolbar and over the bottom bar, and `HomeTabSpec.onBack` turns the menu icon into a closing arrow.
  The panel edits a **draft** kept in `rememberSaveable`; only its "Apply" button hands the filter to the
  ViewModel. Panel and dialog visibility are screen-local `rememberSaveable` state, not `UiState`.
- When the state combines a user choice (a filter) with a result computed from it, the result carries the
  choice it was computed for, so `UiState` never shows a new filter next to the previous list
  (`EntitiesViewModel.ListResult`).
- Keep a list's `LazyListState` above the loading/error `when`, so a reload keeps its scroll position.

### Shared UI (`shared/ui/`)

| Component | Role |
|---|---|
| `AppScaffold` | `Scaffold` + top app bar (title, back **or** menu button: `onBack` / `onMenu`, `actions`) + `snackbarHostState` + `contentWindowInsets`. Home tabs use none (see "Home screen") |
| `TopBarTitle` | Standard title text for the top bar |
| `LoadingIndicator(enabled)` | Centred progress (the legacy turning logo, `MesProgress`) |
| `UnknownErrorView` | Error placeholder (grey text) with an optional retry pill |
| `legacy/` | The legacy styles as components: `MesButton`, `MesAlertDialog`, `MesTitleBand`, `MesSnackbarHost`… (doc 09) |
| `UiError`, `UserMessage` | See above (`UserMessage.kind` picks the legacy message colour) |
| `icons/` | Custom `ImageVector`s, one per file |

---

## Navigation (`shared/navigation/`)

Navigation uses **Navigation 3** (`org.jetbrains.androidx.navigation3:navigation3-ui`, with
`org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-navigation3` for per-entry ViewModels). The back
stack is a list of route objects owned by the app; `NavDisplay` renders it.

API names as of Navigation 3 1.2.0 (checked by compiling): `androidx.navigation3.runtime.{NavKey,
NavBackStack, EntryProviderScope, entryProvider, rememberNavBackStack, rememberSaveableStateHolderNavEntryDecorator}`,
`androidx.navigation3.ui.NavDisplay`, `androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator`
and `androidx.savedstate.serialization.SavedStateConfiguration`. `NavBackStack` is a `MutableList`, so
`add`, `removeLastOrNull`, `subList(...).clear()` work directly.

### Routes

All routes are in one sealed interface. On iOS, route objects cannot be saved by reflection, so every
route is also registered in `navSavedStateConfiguration`.

A route usually carries ids, and its screen's ViewModel reads the data from storage. A screen that only
**shows what its caller already has**, and has no logic of its own, may carry that data in the route and have
no ViewModel (pattern: `Routes.EntityGallery(photoUrls, page)` for the full-screen gallery). Keep such payloads
small (a few dozen strings): the back stack is saved with them.

```kotlin
// shared/navigation/Routes.kt
@Serializable
sealed interface Routes : NavKey {
    @Serializable data object NodeSelection : Routes
    @Serializable data object Login : Routes
    @Serializable data object Home : Routes
    @Serializable data object Products : Routes
    @Serializable data class ProductDetail(val id: Int) : Routes
}

val navSavedStateConfiguration = SavedStateConfiguration {
    serializersModule = SerializersModule {
        polymorphic(NavKey::class) {
            subclass(Routes.NodeSelection::class, Routes.NodeSelection.serializer())
            subclass(Routes.Login::class, Routes.Login.serializer())
            subclass(Routes.Home::class, Routes.Home.serializer())
            subclass(Routes.Products::class, Routes.Products.serializer())
            subclass(Routes.ProductDetail::class, Routes.ProductDetail.serializer())
        }
    }
}

/** Replaces the whole back stack without ever leaving it empty (`NavDisplay` needs one entry). */
fun NavBackStack<NavKey>.replaceAll(routes: List<NavKey>) {
    addAll(routes)
    subList(0, size - routes.size).clear()
}
```

- Route arguments are primitives or strings (ids, flags), never domain objects.
- A new route is added in three places: `Routes`, `navSavedStateConfiguration`, and its feature's entries.

### One entry provider per feature

Each feature declares its screens in `features/<feature>/ui/navigation.kt`. This is the only place that
touches the back stack; screens receive callbacks.

```kotlin
fun EntryProviderScope<NavKey>.productsEntries(backStack: NavBackStack<NavKey>) {
    entry<Routes.Products> {
        ProductsScreen(
            onProductClick = { backStack.add(Routes.ProductDetail(id = it.id)) },
            onBack = { backStack.removeLastOrNull() },
        )
    }
    entry<Routes.ProductDetail> { route ->
        ProductDetailScreen(
            viewModel = koinViewModel(parameters = { parametersOf(route.id) }),
            onBack = { backStack.removeLastOrNull() },
        )
    }
}
```

The route object is the entry's key, so its arguments go straight to the ViewModel through
`parametersOf(...)`; Koin matches them to the leading constructor parameters.

### `Navigation.kt`

```kotlin
@Composable
fun Navigation(viewModel: NavigationViewModel = koinViewModel()) {
    val backStack = rememberNavBackStack(navSavedStateConfiguration, viewModel.startRoute)
    val action by viewModel.action.collectAsStateWithLifecycle()

    LifecycleResumeEffect(viewModel) {
        viewModel.onResumed()                                 // app language may have changed
        onPauseOrDispose { }
    }

    LaunchedEffect(action) {
        val handled = action
        when (handled) {
            NavigationViewModel.UiAction.SessionExpired -> backStack.replaceAll(listOf(Routes.Login))
            is NavigationViewModel.UiAction.OpenDeepLink -> backStack.replaceAll(handled.routes)
            NavigationViewModel.UiAction.None -> return@LaunchedEffect
        }
        viewModel.onActionDone(handled)
    }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),      // ViewModels are scoped to their entry
        ),
        entryProvider = entryProvider {
            onboardingEntries(backStack, onCompleted = viewModel::onIntroDone)
            nodesEntries(backStack, onNodeSelected = viewModel::onNodeSelected)
            homeEntries(backStack, onNodeSelected = viewModel::onNodeSelected, onLanguageSelected = viewModel::onLanguageSelected)
            newsEntries(backStack)
            authEntries(backStack)
        },
    )
}
```

Work that must outlive a screen (the node change and its sync) runs in `NavigationViewModel`, whose
`viewModelScope` lives as long as the navigation: an entry's ViewModel is cleared as soon as the entry
leaves the back stack. The entries receive it as a callback (`onNodeSelected`, `onLanguageSelected`).

`NavigationViewModel`:

- `startRoute`: `Routes.Onboarding` until the onboarding is completed once (`OnboardingLocalDS`, U15), then
  `Routes.NodeSelection` while no node is selected, otherwise `Routes.Home`. When it starts on `Home`, it also runs
  `RefreshAllDataUseCase`. `onIntroDone(node)` marks the onboarding completed, then changes the node as
  `onNodeSelected` does.
  It is computed synchronously from `NodesRepository` (Settings reads are synchronous), so there is no
  loading state. The node can be changed later from the menu (`ChangeNodeUseCase`, doc 03).
- `onResumed()`: called on every resume. Changing the app language outside the app (Android 13+'s per-app
  language setting) recreates the activity but keeps this ViewModel, so the start sync does not run again; when
  the app language differs from the last one seen and a node is selected, it runs `RefreshAllDataUseCase`, which
  clears and resyncs the content (doc 02, "Content scope").
- `onLanguageSelected(language)` (U16, the drawer's language dialog): the current language changes nothing;
  another one goes to `LanguageProvider.setLanguage`, becomes the last one seen (so the resume after Android's
  recreation does not sync twice) and, with a node selected, runs `RefreshAllDataUseCase` at once. Android then
  recreates the activity; iOS rebuilds the UI (`MainViewController`, doc 05).
- Observes `SessionHolder.sessionExpired` (doc 05): clears the stored account (`AuthRepository.clearAccount()`;
  the client already removed the token) and emits `UiAction.SessionExpired`, which replaces the back stack with
  `Routes.Login`. Back from that login leaves the app; a login from there replaces the stack with `Routes.Home`
  (settled in U7). On start it also clears an account stored without its token and refreshes the account when
  logged in.
- After a login (from the drawer, the member card or after an expiry) the login entry replaces the stack with
  `Routes.Home`. A `Home` entry that already exists is kept (see below), **on the tab it was on**: a login started
  from a tab comes back to it (spec `app-shell`); after an expiry the home starts on Entities. Anything to show
  after the login (the "Welcome!" message) travels through a one-shot repository flag, not through the login
  screen.
- Observes `DeepLinkHolder` and emits `UiAction.OpenDeepLink(routes)` (below).

### Home screen (`features/home/`)

`Routes.Home` is the start destination once a node is selected. `HomeScreen` owns the single toolbar, the node
drawer (`ModalNavigationDrawer` + `AppDrawer`) and the bottom bar, laid out by the stateless `HomeLayout` as the
legacy `activity_main`: the `MesTopBar` on top, and below it the drawer, which covers the tab content and the
bottom bar. The menu icon turns into a back arrow while the drawer is open. The tabs are **not routes**. `HomeViewModel` decides which tabs exist (from node flags) and keeps the selected one in
`SavedStateHandle`. Rules:

- A feature whose list is a tab passes its screen to `HomeScreen`'s `when (state.selectedTab)`. The tab screen
  has **no scaffold and no toolbar**: it takes a `modifier` and fills the area `HomeLayout` gives it (already
  padded for the bottom bar). Its title and toolbar actions are a `HomeTabSpec(title, actions)` in `HomeScreen`;
  the feature provides the actions composable (e.g. `EntitiesTopBarActions`), and state they open (the filter
  panel) is hoisted to `HomeScreen` and passed to the tab. Tab ViewModels live in the `Home` entry's store, so the
  actions composable and the tab read the same instance.
- Each tab body is wrapped in `rememberSaveableStateHolder().SaveableStateProvider("<nodeId>:<tab>")`, so its
  scroll survives tab switches and a new node starts fresh.
- Details are pushed on the app back stack above `Home`; back from `Home` leaves the app.
- `replaceAll(listOf(Routes.Home))` while a `Home` entry exists **keeps that entry** (a `data object` route is
  the same key), with its ViewModel and saved state. Whatever must reset on a node change is reset by the
  ViewModel when the node id changes: `HomeViewModel` returns to the Entities tab, and a tab ViewModel
  resets its own state (`EntitiesViewModel` clears the filter and draws a new order). The pattern is a
  collector on `nodesRepository.selectedNode` started in `init` that remembers the last node id.
- `drawerContent` always renders a `ModalDrawerSheet`, even before the node is read: an empty drawer content
  measures 0 wide and the drawer then starts on screen.

Transitions: `NavDisplay`'s defaults. Customize with `transitionSpec` / `popTransitionSpec` only when a
screen needs it.

### Deep links

Navigation 3 has no built-in deep-link handling: the app turns a URL into a back stack.

- `shared/navigation/DeepLinks.kt`: `fun parseDeepLink(url: String, publicUrl: String, base: Routes): List<Routes>?`
  maps each supported URL to the back stack to show, e.g. `[Home, MemberCheck(city, memberId)]` for a member card
  link of the instance's public site (U12). `base` is the route the start would choose now (`Onboarding`,
  `NodeSelection` or `Home`), so a link on a fresh install opens over the onboarding. News and offer links
  come with their units. Unknown URLs return `null` and are ignored.
- `DeepLinkHolder` (`single`, no dependencies) holds the pending URL. Entry points feed it: Android from
  `MainActivity` (`onCreate` and `onNewIntent`, App Links with `autoVerify`), iOS from `onOpenURL` via a
  Kotlin `handleDeepLink(url)` function (Universal Links). Doc 05 shows the entry points.
- `NavigationViewModel` consumes it and emits `OpenDeepLink`.
- `parseDeepLink` is covered by tests (`DeepLinksTest`). The other URLs are defined when the features that own them
  are migrated.

### Dialog entries

A dialog that can open over any screen (a deep link's result, for instance) is a back-stack entry drawn as a dialog:
`NavDisplay(sceneStrategies = listOf(DialogSceneStrategy()))` and the entry's
`metadata = DialogSceneStrategy.dialog(DialogProperties(usePlatformDefaultWidth = false))`. The scene already is a
dialog window, so its content is a `MesDialogPanel` (doc 09), not a `MesAlertDialog`, which would open a second
window. Back and an outside tap pop the entry. Pattern: `memberCheckEntries` (the scanner and the typed-id dialog
replace themselves with the check, so closing the result shows the screen they were opened from). An entry's
ViewModel parameters are passed non-null and, when several share a type, taken by position in an explicit
`viewModel { (a: String, b: String) -> … }` definition: Koin cannot inject a null parameter.

---

## Theme (`theme/`)

`Color.kt`, `Typography.kt` (custom fonts from `composeResources/font`), `Dimens.kt`,
`StyleConstants.kt`, and `Theme.kt`, which defines `AppTheme { }` wrapping `MaterialTheme` with light
and dark color schemes. The theme is static: nodes have no branding of their own. `App()` is
`AppTheme { Navigation() }`.

## Resources

- Strings: `composeResources/values/strings.xml` (default language) plus `values-<lang>/` per locale.
- Keys are snake_case and grouped by feature prefix where it helps (`products_empty`).
- Drawables and fonts go under `composeResources/drawable` and `composeResources/font`. Android launcher
  icons stay in `:androidApp`.
