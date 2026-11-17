# 04 — Presentation layer

## ViewModels

Every ViewModel extends `androidx.lifecycle.ViewModel`, lives next to its screen, and receives
runtime arguments (ids, flags) as **leading constructor parameters**, followed by injected
dependencies.

### State

Exactly one public `state: StateFlow<UiState>`. `UiState` is a nested `data class` with defaults.

Choose the construction style by data source:

**A. Reactive (lists, anything observed from Room)**: derive the state with `combine` + `stateIn`:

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

**B. Imperative (details, forms, one-shot loads)**: use a `MutableStateFlow` loaded in `init`:

```kotlin
class ProductDetailViewModel(
    private val id: Int,
    private val productsRepository: ProductsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    data class UiState(
        val loading: Boolean = true,
        val product: Product = Product.emptyProduct(),
        val error: UiError? = null,
    )

    init {
        viewModelScope.launch { loadProduct() }
    }

    private suspend fun loadProduct() {
        val product = productsRepository.getProductById(id)
        _state.update {
            if (product != null) UiState(loading = false, product = product)
            else UiState(loading = false, error = UiError.Resource(Res.string.error))
        }
    }
}
```

- Secondary state that the screen needs separately (e.g. a search bar's `FilterState`) may be a
  second `StateFlow`, but the main data always goes through `state`.
- Public functions are named after UI events: `onSearch`, `onXClick`, `onSaveClick`, `onToggleX`.
- Use `_state.update { }`, not `_state.value = ...`, when the new state depends on the old one.

### Errors in the UI: `UiError`

Shared type in `shared/ui/UiError.kt`:

```kotlin
sealed interface UiError {
    data class Message(val text: String) : UiError              // server-provided message
    data class Resource(val res: StringResource) : UiError      // our own localized message
}

fun ApiResult<*>.toUiError(): UiError? = when (this) {
    is ApiResult.Success -> null
    is ApiResult.Error -> UiError.Message(message)
    is ApiResult.NetworkError -> UiError.Resource(Res.string.error_no_connection)
}

@Composable
fun UiError.asString(): String = when (this) {
    is UiError.Message -> text
    is UiError.Resource -> stringResource(res)
}
```

Mutation pattern in a ViewModel:

```kotlin
fun onSaveClick(product: Product) {
    viewModelScope.launch {
        _state.update { it.copy(saving = true, error = null) }
        val result = productsRepository.updateProduct(product)
        _state.update { it.copy(saving = false, error = result.toUiError()) }
        if (result is ApiResult.Success) _action.value = UiAction.Close
    }
}
```

### One-shot actions: `UiAction`

Navigation triggers, opening links, showing a snackbar or dialog: these are modelled as state and
consumed by the screen.

```kotlin
private val _action = MutableStateFlow<UiAction>(UiAction.None)
val action: StateFlow<UiAction> = _action.asStateFlow()

sealed interface UiAction {
    data object None : UiAction
    data class OpenLink(val url: String) : UiAction
    data object Close : UiAction
}

fun onActionDone() { _action.value = UiAction.None }
```

The screen reacts inside a `LaunchedEffect` (never directly in composition), then calls `onActionDone()`:

```kotlin
val action by viewModel.action.collectAsStateWithLifecycle()
LaunchedEffect(action) {
    when (val act = action) {
        is UiAction.OpenLink -> linkOpener.openWebBrowser(act.url)
        UiAction.Close -> onBack()
        UiAction.None -> return@LaunchedEffect
    }
    viewModel.onActionDone()
}
```

Validation messages (for example "email required") are also `UiAction`s, such as `UiAction.ShowAlert(ProfileAlertMessage.EmailRequired)`.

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
        LoadingIndicator(enabled = state.loading, modifier = Modifier.fillMaxSize().padding(padding))

        state.error?.let { UnknownErrorView(it.asString()) }
            ?: ProductsList(products = state.products, onProductClick = onProductClick, modifier = Modifier.padding(padding))
    }
}
```

- `XScreen` is the **stateful** entry point. It takes `viewModel` as its first parameter with a
  `koinViewModel()` default, then navigation callbacks. It never takes a `NavController`.
- It collects flows with `collectAsStateWithLifecycle()` and wraps its content in `AppScaffold`.
- Larger UI pieces are **stateless** composables that take plain data and lambdas. They go in the
  same file, or in `XViews.kt` / `views/` when the file grows. Only stateless composables get `@Preview`s.
- Previews use sample objects from `util/preview_demo_data/<feature>.kt`
  (`val product1 = Product.emptyProduct().copy(name = "...")`).
- User-visible text always comes from `stringResource(Res.string.x)`. Strings that must be
  resolved in a ViewModel are passed around as `StringResource`.
- Use Material 3 components only (see doc 08).

### Shared UI (`shared/ui/`)

| Component | Role |
|---|---|
| `AppScaffold` | `Scaffold` + top app bar (title, back button, `actions`) + optional drawer/bottom bar |
| `TopBarTitle` | Standard title text for the top bar |
| `LoadingIndicator(enabled)` | Centered progress indicator |
| `UnknownErrorView` | Error placeholder with optional retry |
| `AppButton`, `AppDialog` | Styled buttons and dialogs |
| `UiError` | See above |
| `icons/` | Custom `ImageVector`s, one per file |

---

## Navigation (`shared/navigation/`)

Type-safe routes in one sealed class, and a single `NavHost` in `Navigation.kt`:

```kotlin
@Serializable
sealed class Routes {
    @Serializable data object Home : Routes()
    @Serializable data object Products : Routes()
    @Serializable data class ProductDetail(val id: Int) : Routes()
}

@Composable
fun Navigation(viewModel: NavigationViewModel = koinViewModel()) {
    val navController = rememberNavController()
    val state by viewModel.state.collectAsStateWithLifecycle()

    if (!state.loading) {
        NavHost(navController = navController, startDestination = state.startDestination) {

            composable<Routes.Products> {
                ProductsScreen(
                    onProductClick = { navController.navigate(Routes.ProductDetail(id = it.id)) },
                    onBack = { navController.popBackStack() },
                )
            }

            composable<Routes.ProductDetail> { backStackEntry ->
                val id = backStackEntry.toRoute<Routes.ProductDetail>().id
                ProductDetailScreen(
                    viewModel = koinViewModel(parameters = { parametersOf(id) }),
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
```

- Route arguments are primitives or strings (ids, flags), never domain objects.
- `NavigationViewModel` decides the start destination (for example "login vs home") from repositories.
- Clearing the back stack: `navigate(route) { launchSingleTop = true; popUpTo(0) { inclusive = true } }`.
- Default transitions: `fadeIn()` / `fadeOut()` for enter, exit, popEnter and popExit.

---

## Theme (`theme/`)

`Color.kt`, `Typography.kt` (custom fonts from `composeResources/font`), `Dimens.kt`,
`StyleConstants.kt`, and `Theme.kt`, which defines `AppTheme { }` wrapping `MaterialTheme` with light
and dark color schemes. `App()` is `AppTheme { Navigation() }`.

## Resources

- Strings: `composeResources/values/strings.xml` (default language) plus `values-<lang>/` per locale.
- Keys are snake_case and grouped by feature prefix where it helps (`products_empty`).
- Drawables and fonts go under `composeResources/drawable` and `composeResources/font`. Android launcher
  icons stay in `:androidApp`.
