# 02 — Data layer

A feature's `data/` package contains **data sources** (one per storage technology), a
**repository** that coordinates them, and **mappers**.

| Type | Talks to | Returns | Example |
|---|---|---|---|
| `<X>RemoteDS` | `HttpClient` + `ApiEndpoint` | `ApiResult<<X>Response>` | `BandsRemoteDS` |
| `<X>Dao` | Room | `Flow<List<<X>Entity>>`, `suspend` entities | `BandsDao` |
| `<X>CacheDS` / `<X>LocalDS` | `Settings` | `@Serializable` objects via properties | `PrefsCacheDS`, `FestivalsLocalDS` |
| `<X>Repository` | the above | domain models (`Flow`, `StateFlow`, `ApiResult`) | `BandsRepository` |

Data sources are dumb: no business logic, no mapping to domain, no cross-source calls.

---

## Networking

### `ApiEndpoint`

Single place that knows the base URL and builds paths.

```kotlin
class ApiEndpoint(/* source of the base URL, e.g. a CacheDS or a constant */) {
    companion object {
        const val API_PATH = "/api/v1/"
    }

    val url: String? get() = /* base url */

    fun getEndpoint(path: String) = "${url}${API_PATH}${path}"
}
```

### `HttpClient`

One `single<HttpClient>` defined in `di.kt`:

- `expectSuccess = false` — status codes are handled by `safeRequest`, not by exceptions.
- `ContentNegotiation` with `Json { ignoreUnknownKeys = true }`.
- `Logging` piped to Napier at `LogLevel.INFO`.
- A `createClientPlugin("DynamicHeaders")` that adds per-request headers (language, `Authorization`)
  read from injected holders — never from global mutable state (see `SessionHolder`, doc 05).

### `ApiResult` and `safeRequest` (`api/ApiWrapper.kt`)

```kotlin
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>
    data class Error(val code: Int, val message: String) : ApiResult<Nothing>   // server answered non-2xx
    data class NetworkError(val exception: Throwable) : ApiResult<Nothing>      // no answer / parse failure
}

suspend inline fun <reified T> safeRequest(block: () -> HttpResponse): ApiResult<T>
```

`safeRequest` deserializes the body on 2xx, turns an error body (`{"field": ["msg", ...]}`) into
a human-readable message via `JsonObject.toLegibleMessage()`, and catches every exception into
`NetworkError`. Copy Festiverso's implementation verbatim, plus these helpers:

```kotlin
inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(data))
    is ApiResult.Error -> this
    is ApiResult.NetworkError -> this
}

inline fun <T> ApiResult<T>.onSuccess(block: (T) -> Unit): ApiResult<T> =
    also { if (it is ApiResult.Success) block(it.data) }

inline fun <T> ApiResult<T>.onFailure(block: (ApiResult<Nothing>) -> Unit): ApiResult<T> =
    also { if (it !is ApiResult.Success) block(it as ApiResult<Nothing>) }
```

### RemoteDS

```kotlin
class ProductsRemoteDS(private val client: HttpClient, private val apiEndpoint: ApiEndpoint) {

    suspend fun getProducts(): ApiResult<List<ProductResponse>> =
        safeRequest { client.get(apiEndpoint.getEndpoint("products/")) }

    suspend fun updateProduct(id: Int, body: ProductRequest): ApiResult<ProductResponse> =
        safeRequest {
            client.patch(apiEndpoint.getEndpoint("products/$id/")) {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
}

@Serializable
data class ProductResponse(
    @SerialName("id") val id: Int,
    @SerialName("name") val name: String,
    @SerialName("unit_price") val unitPrice: Double?,
)
```

- DTOs live in the same file as their RemoteDS, are `@Serializable`, and annotate **every** field
  with `@SerialName` (even when the name matches), using the API's snake_case.
- Nullable fields for anything the API may omit. DTOs are never shown to the UI.
- Request bodies: `<X>Request` DTOs; form/multipart bodies may use `Map<String, String>`.

---

## Persistence (Room 3)

### Entities and DAOs

The entity is declared in the same file as its DAO. DAOs extend `BaseDao<T>`.

```kotlin
@Dao
interface ProductsDao : BaseDao<ProductEntity> {

    @Query("SELECT * FROM ProductEntity")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM ProductEntity")
    suspend fun getProducts(): List<ProductEntity>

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
    val unitPrice: Double?,
)
```

- Naming: `observeX(): Flow<...>` for reactive reads, `getX()` for one-shot `suspend` reads.
- Full-list syncs use `deleteAndInsertAll` inside `@Transaction`.
- Local-only user state that must survive a sync (favourites, "read" flags, notes) goes in a
  **separate entity/DAO** (`EventFav`/`EventFavDao`, `NewsReadEntity`/`NewsReadDao`), so
  `deleteAndInsertAll` doesn't wipe it.
- Lists or nested objects in a column use a `@ColumnTypeConverter` in `database/converters.kt`
  (comma-separated for `List<Int>`, JSON via kotlinx-serialization for objects).
- A feature with several DAOs puts them in `data/db/`.

### `AppDatabase`

```kotlin
const val DATABASE_NAME = "mes.db"

@Database(
    version = 1,
    entities = [ProductEntity::class, /* ... */],
    autoMigrations = [
        // AutoMigration(from = 1, to = 2), // <what changed>
    ],
    exportSchema = true,
)
@ConstructedBy(AppDatabaseConstructor::class)
@ColumnTypeConverters(IntListConverter::class /* ... */)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productsDao(): ProductsDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

fun getAppDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase = builder
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(Dispatchers.IO)
    .build()
```

- Every schema change bumps `version` and adds an `AutoMigration` with a one-line comment.
  Never use destructive migration.
- `getDatabaseBuilder(...)` is a plain function per platform (`androidMain` takes a `Context`).
- Each DAO is exposed to Koin as `single<XDao> { get<AppDatabase>().xDao() }`.

---

## Key-value storage (`Settings`)

For single objects that don't need queries (selected item, user preferences, cached profile,
session token).

```kotlin
class SessionCacheDS(private val settings: Settings) {

    companion object {
        const val SESSION = "session"
    }

    @OptIn(ExperimentalSerializationApi::class, ExperimentalSettingsApi::class)
    var session: Session?
        get() = settings.decodeValueOrNull(Session.serializer(), SESSION)
        set(value) = value?.let { settings.encodeValue(Session.serializer(), SESSION, it) }
            ?: settings.removeValue(Session.serializer(), SESSION)
}
```

- Keys are `const val`s in the companion.
- A nullable property means "absent → remove key". A non-null property returns a default object.
- Use `CacheDS` for data cached from the server and `LocalDS` for data that is purely local.

---

## Repositories

A repository is a **concrete class** (no interface) that:

1. exposes domain data observed from local storage — `val xs: Flow<List<X>>` or a `StateFlow`,
2. offers one-shot reads — `suspend fun getXById(id): X?`,
3. syncs remote → local — `suspend fun syncXs(): ApiResult<Unit>`,
4. performs mutations — `suspend fun updateX(x): ApiResult<X>`,
5. clears its data — `suspend fun deleteAll()`.

```kotlin
class ProductsRepository(
    private val productsDao: ProductsDao,
    private val productsRemoteDS: ProductsRemoteDS,
    private val categoriesRepository: CategoriesRepository,
) {

    val products: Flow<List<Product>> =
        combine(productsDao.observeProducts(), categoriesRepository.categories) { products, categories ->
            products.map { it.toDomainProduct(categories) }
        }

    suspend fun getProductById(id: Int): Product? =
        productsDao.getProductById(id)?.toDomainProduct(categoriesRepository.getCategories())

    suspend fun syncProducts(): ApiResult<Unit> =
        productsRemoteDS.getProducts()
            .onSuccess { response -> productsDao.deleteAndInsertAll(response.map { it.toDbProduct() }) }
            .onFailure { Napier.e("syncProducts failed: $it") }
            .map { }

    suspend fun updateProduct(product: Product): ApiResult<Product> =
        productsRemoteDS.updateProduct(product.id, product.toRequest())
            .onSuccess { productsDao.insert(it.toDbProduct()) }
            .map { it.toDbProduct().toDomainProduct(categoriesRepository.getCategories()) }

    suspend fun deleteAll() = productsDao.deleteAll()
}
```

Rules:

- **Repositories never throw** on network/API failures and never wrap code in `runCatching` to hide
  errors; they return `ApiResult`. (Programming errors may still throw.)
- Repositories may depend on other repositories to enrich domain models (e.g. resolving a tag
  id into a `Tag`). Avoid cycles; if two repositories need each other, extract a use case.
- In-memory state that isn't in Room (e.g. the current profile) is exposed as
  `private val _xState = MutableStateFlow<X?>(null); val xState: StateFlow<X?> = _xState.asStateFlow()`
  and refreshed with a `loadX()` function after each write.
- Values that are derived from configuration (such as media base URLs) are computed in the repository and
  passed to the mapper; mappers stay pure.

---

## Mappers (`data_mappers.kt`)

Top-level extension functions, one file per feature `data` package:

| Direction | Name |
|---|---|
| Response → Entity | `XResponse.toDbX(): XEntity` |
| Entity → Domain | `XEntity.toDomainX(<related data>): X` |
| Response → Cache model | `XResponse.toCacheX()` |
| Domain → Request | `X.toRequest(): XRequest` |

Use named arguments for every field. Mappers are pure functions: no I/O and no Koin lookups.
