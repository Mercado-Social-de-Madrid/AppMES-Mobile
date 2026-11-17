# 03 — Domain layer

The domain layer is intentionally thin (as in Festiverso): **models** plus a few **use cases**.
There are no repository interfaces in `domain/`. ViewModels call repositories directly.

## Domain models

```kotlin
data class Product(
    val id: Int,
    val name: String,
    val unitPrice: Double? = null,
    val category: Category? = null,
) {
    companion object {
        fun emptyProduct() = Product(0, "")
    }

    val hasPrice: Boolean
        get() = unitPrice != null
}
```

- Plain `data class`, immutable `val`s, sensible defaults for optional fields.
- References to other domain objects are resolved (e.g. `category: Category?`, not `categoryId`).
- `companion object { fun emptyX() }` provides a placeholder used as the initial `UiState` value.
- Small derived properties (computed `get()`) and pure helper functions belong here.
- Closed sets of values use `enum class` or `sealed class` (e.g. `PlaceCategory.Venue / Custom / Unknown`).
- Mark a model `@Serializable` only when it's persisted through `Settings`.
- No Room, Ktor or Compose imports. `kotlinx-datetime` and `kotlinx-serialization` annotations are allowed.

## Use cases

Create a use case **only** when the logic coordinates several repositories or is reused by
several ViewModels (Festiverso's `RefreshAllDataUseCase` is the canonical example). Logic that
involves a single repository stays in that repository or in the ViewModel.

```kotlin
class RefreshAllDataUseCase(
    private val categoriesRepository: CategoriesRepository,
    private val productsRepository: ProductsRepository,
    private val ordersRepository: OrdersRepository,
    private val connectivityChecker: ConnectivityChecker,
) {

    private val _syncStateFlow = MutableStateFlow(SyncDataState())
    val syncStateFlow: StateFlow<SyncDataState> = _syncStateFlow.asStateFlow()

    data class SyncDataState(val syncing: Boolean = false)

    suspend operator fun invoke() = coroutineScope {
        if (!connectivityChecker.isConnected()) return@coroutineScope

        _syncStateFlow.update { SyncDataState(syncing = true) }

        categoriesRepository.syncCategories()          // dependencies first

        listOf(                                         // independent syncs in parallel
            async { productsRepository.syncProducts() },
            async { ordersRepository.syncOrders() },
        ).awaitAll()

        _syncStateFlow.update { SyncDataState(syncing = false) }
    }
}
```

- Name: `<Verb><Noun>UseCase`, with a single `suspend operator fun invoke(...)`.
- Location: `features/<feature>/domain/`.
- Registered as `singleOf(::XUseCase)` when it holds shared state (such as `syncStateFlow`), and
  `factoryOf(::XUseCase)` otherwise.
- Sync ordering: run syncs that others depend on first, run independent ones in parallel with
  `async`/`awaitAll`, and run syncs whose `Flow` combines with the others last.
