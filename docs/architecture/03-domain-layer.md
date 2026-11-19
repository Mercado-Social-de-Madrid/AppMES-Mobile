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
- `companion object { fun emptyX() }` provides a placeholder for **previews and form defaults**. It is not
  used as the initial value of a screen's `UiState`: a screen that loads an `X` holds `x: X?` until it is
  loaded, so "not loaded yet" and "not found" stay distinguishable (doc 04).
- Small derived properties (computed `get()`) and pure helper functions belong here.
- Closed sets of values use `enum class` or `sealed class` (e.g. `PlaceCategory.Venue / Custom / Unknown`).
- Amounts are `Double` (euros). See the amount conventions in doc 06.
- Mark a model `@Serializable` only when it's persisted through `Settings`.
- No Room, Ktor or Compose imports. `kotlinx-datetime` and `kotlinx-serialization` annotations are allowed.

## Use cases

Create a use case **only** when the logic coordinates several repositories or is reused by
several ViewModels (Festiverso's `RefreshAllDataUseCase` is the canonical example). Logic that
involves a single repository stays in that repository or in the ViewModel.

```kotlin
class RefreshAllDataUseCase(
    private val nodesRepository: NodesRepository,
    private val categoriesRepository: CategoriesRepository,
    private val productsRepository: ProductsRepository,
    private val ordersRepository: OrdersRepository,
    private val syncCacheDS: SyncCacheDS,
    private val contentLanguage: ContentLanguageProvider,
) {

    private val mutex = Mutex()

    private val _syncStateFlow = MutableStateFlow(SyncDataState())
    val syncStateFlow: StateFlow<SyncDataState> = _syncStateFlow.asStateFlow()

    data class SyncDataState(
        val syncing: Boolean = false,
        val failures: List<ApiResult.Failure> = emptyList(),
    )

    /** Runs one sync at a time; a call made while a sync is running waits for it and then runs again. */
    suspend operator fun invoke(): List<ApiResult.Failure> = mutex.withLock {
        _syncStateFlow.update { it.copy(syncing = true) }
        try {
            clearIfScopeChanged()

            val failures = buildList {
                add(categoriesRepository.syncCategories())          // dependencies first
                addAll(
                    coroutineScope {                                 // independent syncs in parallel
                        listOf(
                            async { productsRepository.syncProducts() },
                            async { ordersRepository.syncOrders() },
                        ).awaitAll()
                    },
                )
            }.filterIsInstance<ApiResult.Failure>()

            _syncStateFlow.update { SyncDataState(syncing = false, failures = failures) }
            failures
        } finally {
            _syncStateFlow.update { it.copy(syncing = false) }       // also on error or cancellation
        }
    }

    /** Room holds content for one (node, language) only — doc 02, "Content scope". */
    private suspend fun clearIfScopeChanged() {
        val current = ContentScope(nodesRepository.getSelectedNodeId(), contentLanguage.current())
        if (syncCacheDS.getLastScope() != current) {
            categoriesRepository.deleteAll()
            productsRepository.deleteAll()
            ordersRepository.deleteAll()
            syncCacheDS.setLastScope(current)
        }
    }
}
```

- Name: `<Verb><Noun>UseCase`, with a single `suspend operator fun invoke(...)`.
- Location: `features/<feature>/domain/`.
- Registered as `singleOf(::XUseCase)` when it holds shared state (such as `syncStateFlow` or a `Mutex`),
  and `factoryOf(::XUseCase)` otherwise.
- Sync ordering: run syncs that others depend on first, run independent ones in parallel with
  `async`/`awaitAll`, and run syncs whose `Flow` combines with the others last.
- Use cases **aggregate** results: return the failures (or an `ApiResult`) so the caller decides what to
  show. Shared state such as `syncing` is reset in `finally`.
- Don't check connectivity before syncing: the check is racy and `safeRequest` already reports offline
  failures as `NetworkError`. Connectivity is observed as a `Flow` for UI purposes only (doc 05).
- Content-scope changes (node, language) always go through `RefreshAllDataUseCase`, so clearing and
  resyncing happen under the same `Mutex`:

```kotlin
class ChangeNodeUseCase(
    private val nodesRepository: NodesRepository,
    private val refreshAllData: RefreshAllDataUseCase,
) {
    suspend operator fun invoke(node: Node): List<ApiResult.Failure> {
        nodesRepository.selectNode(node)
        return refreshAllData()
    }
}
```
