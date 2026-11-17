# 07 — Golden feature

A complete feature with a list and a detail screen, synced from the API into Room. It follows
Festiverso's `bands` feature, normalized per this spec. `Product` is an illustrative name. When
you create a feature, copy this structure and rename.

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
    ├── list/
    │   ├── ProductsScreen.kt
    │   └── ProductsViewModel.kt
    └── detail/
        ├── ProductDetailScreen.kt
        └── ProductDetailViewModel.kt
util/preview_demo_data/products.kt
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
        fun emptyProduct() = Product(0, "")
    }
}
```

## data/ProductsRemoteDS.kt

```kotlin
package net.mercadosocial.moneda.features.products.data

class ProductsRemoteDS(private val client: HttpClient, private val apiEndpoint: ApiEndpoint) {

    suspend fun getProducts(): ApiResult<List<ProductResponse>> =
        safeRequest { client.get(apiEndpoint.getEndpoint("products/")) }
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
    suspend fun getProductById(id: Int): ProductEntity?

    @Query("DELETE FROM ProductEntity")
    suspend fun deleteAll()

    @Transaction
    suspend fun deleteAndInsertAll(items: List<ProductEntity>) {
        deleteAll()
        insertAll(items)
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

fun ProductEntity.toDomainProduct(urlMedia: String): Product = Product(
    id = id,
    name = name,
    description = description,
    unitPrice = unitPrice,
    imageUrl = image?.let { urlMedia + it },
)
```

## data/ProductsRepository.kt

```kotlin
package net.mercadosocial.moneda.features.products.data

class ProductsRepository(
    private val productsDao: ProductsDao,
    private val productsRemoteDS: ProductsRemoteDS,
    private val apiEndpoint: ApiEndpoint,
) {

    private val urlMedia: String
        get() = apiEndpoint.url?.let { "$it/media/" } ?: ""

    val products: Flow<List<Product>> =
        productsDao.observeProducts().map { list -> list.map { it.toDomainProduct(urlMedia) } }

    suspend fun getProductById(id: Int): Product? =
        productsDao.getProductById(id)?.toDomainProduct(urlMedia)

    suspend fun syncProducts(): ApiResult<Unit> =
        productsRemoteDS.getProducts()
            .onSuccess { response -> productsDao.deleteAndInsertAll(response.map { it.toDbProduct() }) }
            .onFailure { Napier.e("syncProducts failed: $it") }
            .map { }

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
        LoadingIndicator(enabled = state.loading, modifier = Modifier.fillMaxSize().padding(padding))

        state.error?.let { UnknownErrorView(message = it.asString(), onRetry = viewModel::onRefresh) }
            ?: ProductsList(
                products = state.products,
                onProductClick = onProductClick,
                modifier = Modifier.padding(padding),
            )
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
    private val productsRepository: ProductsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _action = MutableStateFlow<UiAction>(UiAction.None)
    val action: StateFlow<UiAction> = _action.asStateFlow()

    data class UiState(
        val loading: Boolean = true,
        val product: Product = Product.emptyProduct(),
        val error: UiError? = null,
    )

    sealed interface UiAction {
        data object None : UiAction
        data class OpenLink(val url: String) : UiAction
    }

    init {
        viewModelScope.launch { loadProduct() }
    }

    private suspend fun loadProduct() {
        val product = productsRepository.getProductById(id)
        _state.value = product
            ?.let { UiState(loading = false, product = it) }
            ?: UiState(loading = false, error = UiError.Resource(Res.string.error))
    }

    fun onImageClick() {
        _state.value.product.imageUrl?.let { _action.value = UiAction.OpenLink(it) }
    }

    fun onActionDone() {
        _action.value = UiAction.None
    }
}
```

## ui/detail/ProductDetailScreen.kt

```kotlin
package net.mercadosocial.moneda.features.products.ui.detail

@Composable
fun ProductDetailScreen(
    viewModel: ProductDetailViewModel = koinViewModel(),
    linkOpener: LinkOpener = koinInject(),
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()

    LaunchedEffect(action) {
        when (val act = action) {
            is ProductDetailViewModel.UiAction.OpenLink -> linkOpener.openWebBrowser(act.url)
            ProductDetailViewModel.UiAction.None -> return@LaunchedEffect
        }
        viewModel.onActionDone()
    }

    AppScaffold(onBack = onBack) { padding ->
        when {
            state.loading -> LoadingIndicator(enabled = true, modifier = Modifier.fillMaxSize())
            state.error != null -> UnknownErrorView(message = state.error!!.asString())
            else -> ProductDetailContent(
                product = state.product,
                onImageClick = viewModel::onImageClick,
                modifier = Modifier.padding(padding),
            )
        }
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
// database/AppDatabase.kt
entities = [ProductEntity::class, ...]
abstract fun productsDao(): ProductsDao

// di.kt — dataModule
single<ProductsDao> { get<AppDatabase>().productsDao() }
singleOf(::ProductsRemoteDS)
singleOf(::ProductsRepository)

// di.kt — viewModelsModule
viewModelOf(::ProductsViewModel)
viewModelOf(::ProductDetailViewModel)

// shared/navigation/Navigation.kt
@Serializable data object Products : Routes()
@Serializable data class ProductDetail(val id: Int) : Routes()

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

// features/home/domain/RefreshAllDataUseCase.kt
async { productsRepository.syncProducts() }
```
