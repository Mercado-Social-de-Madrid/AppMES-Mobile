# 07 — Golden feature

A complete feature with a list and a detail screen, scoped to the selected territorial node and synced
from the API into Room. It follows Festiverso's `bands` feature, normalized per this spec. `Product` is
an illustrative name. When you create a feature, copy this structure and rename.

```
features/products/
├── data/
│   ├── ProductsDao.kt
│   ├── ProductsRemoteDS.kt
│   ├── ProductsRepository.kt
│   └── data_mappers.kt
├── domain/
│   └── Product.kt
└── ui/
    ├── navigation.kt
    ├── list/
    │   ├── ProductsScreen.kt
    │   └── ProductsViewModel.kt
    └── detail/
        ├── ProductDetailScreen.kt
        └── ProductDetailViewModel.kt
util/preview_demo_data/products.kt
commonTest/.../features/products/
├── ProductsRepositoryTest.kt
├── ProductsViewModelTest.kt
└── FakeProductsDao.kt
```

## domain/Product.kt

```kotlin
package net.mercadosocial.moneda.features.products.domain

data class Product(
    val id: Int,
    val name: String,
    val description: String? = null,
    val unitPrice: Double? = null,
    val imageUrl: String? = null,
) {
    companion object {
        fun emptyProduct() = Product(0, "")        // previews and form defaults only
    }
}
```

## data/ProductsRemoteDS.kt

```kotlin
package net.mercadosocial.moneda.features.products.data

class ProductsRemoteDS(private val client: HttpClient) {

    suspend fun getProducts(nodeId: Long): ApiResult<List<ProductResponse>> =
        safeRequest { client.get(nodePath(nodeId, "products/")) }
}

@Serializable
data class ProductResponse(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String,
    @SerialName("description") val description: String?,
    @SerialName("unit_price") val unitPrice: Double?,
    @SerialName("image") val image: String?,
)
```

## data/ProductsDao.kt

```kotlin
package net.mercadosocial.moneda.features.products.data

@Dao
interface ProductsDao : BaseDao<ProductEntity> {

    @Query("SELECT * FROM ProductEntity ORDER BY name")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM ProductEntity WHERE id = :id")
    fun observeProductById(id: Int): Flow<ProductEntity?>

    @Query("DELETE FROM ProductEntity WHERE id NOT IN (:ids)")
    suspend fun deleteAllExcept(ids: List<Int>)

    @Query("DELETE FROM ProductEntity")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(items: List<ProductEntity>) {
        upsertAll(items)
        deleteAllExcept(items.map { it.id })
    }
}

@Entity
data class ProductEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val description: String?,
    val unitPrice: Double?,
    val image: String?,
)
```

## data/data_mappers.kt

```kotlin
package net.mercadosocial.moneda.features.products.data

fun ProductResponse.toDbProduct(): ProductEntity = ProductEntity(
    id = id,
    name = name,
    description = description,
    unitPrice = unitPrice,
    image = image,
)

fun ProductEntity.toDomainProduct(mediaUrl: String): Product = Product(
    id = id,
    name = name,
    description = description,
    unitPrice = unitPrice,
    imageUrl = image?.let { mediaUrl + it },
)
```

## data/ProductsRepository.kt

```kotlin
package net.mercadosocial.moneda.features.products.data

class ProductsRepository(
    private val productsDao: ProductsDao,
    private val productsRemoteDS: ProductsRemoteDS,
    private val nodesRepository: NodesRepository,
    private val apiEndpoint: ApiEndpoint,
) {

    val products: Flow<List<Product>> =
        productsDao.observeProducts().map { list -> list.map { it.toDomainProduct(apiEndpoint.mediaUrl) } }

    fun observeProduct(id: Int): Flow<Product?> =
        productsDao.observeProductById(id).map { it?.toDomainProduct(apiEndpoint.mediaUrl) }

    suspend fun syncProducts(): ApiResult<Unit> {
        val nodeId = nodesRepository.getSelectedNodeId() ?: return ApiResult.Success(Unit) // no node yet
        return productsRemoteDS.getProducts(nodeId)
            .onSuccess { response ->
                if (nodesRepository.getSelectedNodeId() == nodeId) {          // node unchanged meanwhile
                    productsDao.replaceAll(response.map { it.toDbProduct() })
                }
            }
            .onFailure { Logger.e { "syncProducts failed: $it" } }
            .map { }
    }

    suspend fun deleteAll() = productsDao.deleteAll()
}
```

## ui/list/ProductsViewModel.kt

```kotlin
package net.mercadosocial.moneda.features.products.ui.list

class ProductsViewModel(
    private val productsRepository: ProductsRepository,
) : ViewModel() {

    private val _filterState = MutableStateFlow(FilterState())
    val filterState: StateFlow<FilterState> = _filterState.asStateFlow()

    private val _syncError = MutableStateFlow<UiError?>(null)

    val state: StateFlow<UiState> =
        combine(productsRepository.products, filterState, _syncError) { products, filter, error ->
            UiState(
                searchText = filter.text,
                products = products.filter { !filter.isActivated || it.matchesAny(filter.text, Product::name) },
                error = error,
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

    data class FilterState(
        val text: String = "",
        val visible: Boolean = false,
    ) {
        val isActivated: Boolean
            get() = text.isNotBlank()
    }

    fun onSearch(text: String) {
        _filterState.update { it.copy(text = text) }
    }

    fun onToggleSearchBarVisibility() {
        _filterState.update { FilterState(visible = !it.visible) }
    }

    fun onRefresh() {
        viewModelScope.launch {
            _syncError.value = null
            _syncError.value = productsRepository.syncProducts().toUiError()
        }
    }
}
```

## ui/list/ProductsScreen.kt

```kotlin
package net.mercadosocial.moneda.features.products.ui.list

@Composable
fun ProductsScreen(
    viewModel: ProductsViewModel = koinViewModel(),
    onProductClick: (Product) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.products)) },
        onBack = onBack,
        actions = {
            IconButton(onClick = viewModel::onToggleSearchBarVisibility) {
                Icon(
                    if (filterState.visible) Icons.Outlined.SearchOff else Icons.Outlined.Search,
                    contentDescription = stringResource(Res.string.search),
                )
            }
        },
    ) { padding ->
        val error = state.error
        when {
            state.loading -> LoadingIndicator(enabled = true, modifier = Modifier.fillMaxSize().padding(padding))
            error != null -> UnknownErrorView(message = error.asString(), onRetry = viewModel::onRefresh)
            else -> ProductsList(
                products = state.products,
                onProductClick = onProductClick,
                modifier = Modifier.padding(padding),
            )
        }
    }
}

@Composable
fun ProductsList(
    products: List<Product>,
    onProductClick: (Product) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier) {
        items(products, key = { it.id }) { product ->
            ListItem(
                headlineContent = { Text(product.name) },
                modifier = Modifier.clickable { onProductClick(product) },
            )
        }
    }
}

@Preview
@Composable
private fun ProductsListPreview() {
    AppTheme { ProductsList(products = listOf(product1, product2), onProductClick = {}) }
}
```

## ui/detail/ProductDetailViewModel.kt

```kotlin
package net.mercadosocial.moneda.features.products.ui.detail

class ProductDetailViewModel(
    private val id: Int,
    productsRepository: ProductsRepository,
) : ViewModel() {

    val state: StateFlow<UiState> =
        productsRepository.observeProduct(id)
            .map { product -> UiState(loading = false, product = product) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    private val _action = MutableStateFlow<UiAction>(UiAction.None)
    val action: StateFlow<UiAction> = _action.asStateFlow()

    data class UiState(
        val loading: Boolean = false,
        val product: Product? = null,
    ) {
        val notFound: Boolean get() = !loading && product == null
    }

    sealed interface UiAction {
        data object None : UiAction
        data class OpenLink(val url: String) : UiAction
    }

    fun onImageClick() {
        state.value.product?.imageUrl?.let { _action.value = UiAction.OpenLink(it) }
    }

    fun onActionDone(handled: UiAction) {
        _action.compareAndSet(handled, UiAction.None)
    }
}
```

## ui/detail/ProductDetailScreen.kt

```kotlin
package net.mercadosocial.moneda.features.products.ui.detail

@Composable
fun ProductDetailScreen(
    viewModel: ProductDetailViewModel = koinViewModel(),
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(action) {
        val handled = action
        when (handled) {
            is ProductDetailViewModel.UiAction.OpenLink -> uriHandler.openUri(handled.url)
            ProductDetailViewModel.UiAction.None -> return@LaunchedEffect
        }
        viewModel.onActionDone(handled)
    }

    AppScaffold(onBack = onBack) { padding ->
        val product = state.product
        when {
            state.loading -> LoadingIndicator(enabled = true, modifier = Modifier.fillMaxSize())
            product == null -> UnknownErrorView(message = stringResource(Res.string.product_not_found))
            else -> ProductDetailContent(
                product = product,
                onImageClick = viewModel::onImageClick,
                modifier = Modifier.padding(padding),
            )
        }
    }
}
```

## ui/navigation.kt

```kotlin
package net.mercadosocial.moneda.features.products.ui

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

## util/preview_demo_data/products.kt

```kotlin
val product1 = Product.emptyProduct().copy(id = 1, name = "Organic coffee 250g", unitPrice = 4.5)
val product2 = Product.emptyProduct().copy(id = 2, name = "Olive oil 1L", unitPrice = 9.9)
```

## Wiring

```kotlin
// database/AppDatabase.kt — bump version, add AutoMigration with a comment
entities = [ProductEntity::class, ...]
abstract fun productsDao(): ProductsDao

// di.kt — dataModule
single<ProductsDao> { get<AppDatabase>().productsDao() }
singleOf(::ProductsRemoteDS)
singleOf(::ProductsRepository)

// di.kt — viewModelsModule
viewModelOf(::ProductsViewModel)
viewModelOf(::ProductDetailViewModel)

// shared/navigation/Routes.kt
@Serializable data object Products : Routes
@Serializable data class ProductDetail(val id: Int) : Routes
// ...and in navSavedStateConfiguration:
subclass(Routes.Products::class, Routes.Products.serializer())
subclass(Routes.ProductDetail::class, Routes.ProductDetail.serializer())

// shared/navigation/Navigation.kt — inside entryProvider { }
productsEntries(backStack)

// features/home/domain/RefreshAllDataUseCase.kt
async { productsRepository.syncProducts() }       // and productsRepository.deleteAll() in clearIfScopeChanged()
```

## Tests (`commonTest`)

```kotlin
/** DAOs are interfaces, so repository and ViewModel tests use an in-memory fake. */
class FakeProductsDao : ProductsDao {
    val rows = MutableStateFlow<List<ProductEntity>>(emptyList())

    override fun observeProducts() = rows.map { list -> list.sortedBy { it.name } }
    override fun observeProductById(id: Int) = rows.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun upsert(item: ProductEntity) = upsertAll(listOf(item))
    override suspend fun upsertAll(items: List<ProductEntity>) =
        rows.update { old -> (old.associateBy { it.id } + items.associateBy { it.id }).values.toList() }
    override suspend fun delete(item: ProductEntity) = rows.update { it - item }
    override suspend fun deleteAllExcept(ids: List<Int>) = rows.update { list -> list.filter { it.id in ids } }
    override suspend fun deleteAll() = rows.update { emptyList() }
}

class ProductsRepositoryTest {

    @Test
    fun syncReplacesProductsOfTheSelectedNode() = runTest {
        val engine = MockEngine { request ->
            assertEquals("/api/v2/nodes/1/products/", request.url.encodedPath)
            respond(
                content = """[{"id": 1, "name": "Coffee", "description": null, "unit_price": 4.5, "image": null}]""",
                headers = headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val dao = FakeProductsDao()
        val repository = productsRepository(engine, dao, selectedNodeId = 1)

        assertIs<ApiResult.Success<Unit>>(repository.syncProducts())
        repository.products.test {
            assertEquals(listOf("Coffee"), awaitItem().map { it.name })
        }
    }
}
```

`productsRepository(...)` is a test helper that builds the real `HttpClient` with `createHttpClient(engine = …)`,
the real `ProductsRemoteDS` and a `NodesRepository` backed by `MapSettings`. `ProductsViewModelTest` uses
the same pieces with `Dispatchers.setMain(StandardTestDispatcher())` and Turbine.
