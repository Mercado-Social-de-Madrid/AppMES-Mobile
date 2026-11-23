# 02 — Data layer

A feature's `data/` package contains **data sources** (one per storage technology), a
**repository** that coordinates them, and **mappers**.

| Type | Talks to | Returns | Example |
|---|---|---|---|
| `<X>RemoteDS` | `HttpClient` | `ApiResult<<X>Response>` | `BandsRemoteDS` |
| `<X>Dao` | Room | `Flow<List<<X>Entity>>`, `suspend` entities | `BandsDao` |
| `<X>CacheDS` / `<X>LocalDS` | `ObservableSettings` | `Flow` + synchronous getter, setter | `NodeCacheDS` |
| `SecureStorage` | Keychain / Android Keystore (doc 05) | `String?` | used by `SessionHolder` |
| `<X>Repository` | the above | domain models (`Flow`, `StateFlow`, `ApiResult`) | `BandsRepository` |

Data sources are dumb: no business logic, no mapping to domain, no cross-source calls.

---

## Networking

### `ApiEndpoint` (`api/ApiEndpoint.kt`)

Single place that knows the server URLs. Both come from the instance config (doc 08, row 14) and always end
with `/`: `baseUrl` is the server the app talks to, `publicUrl` the public Mercado Social site. URLs other apps or
devices read (QR codes, later App Links) are built on `publicUrl`, so a build against a test server still produces
production ones. The constructor rejects an empty or malformed value (`baseUrl` `http(s)`, `publicUrl` `https`, both
ending with "/") without printing it, so a fork that leaves the template empty fails at startup.

```kotlin
class ApiEndpoint(val baseUrl: String, val publicUrl: String) {   // InstanceConfig.BASE_URL / PUBLIC_URL
    val apiUrl: String get() = "${baseUrl}api/v2/"
    val mediaUrl: String get() = "${baseUrl}media/"
    val host: String get() = Url(baseUrl).host

    fun memberCardUrl(city: String, memberId: String): String = "${publicUrl}socia/?city=$city&member_id=$memberId"
}

/** Path of a resource scoped to a territorial node, e.g. `nodePath(1, "offers/")` → `nodes/1/offers/`. */
fun nodePath(nodeId: Long, path: String): String = "nodes/$nodeId/$path"
```

The `HttpClient` sets `apiUrl` with `defaultRequest`, so RemoteDS calls use **relative paths without a
leading slash** (`"consumer/"`, `nodePath(nodeId, "providers/")`). Calls to other servers pass an absolute
URL, which overrides the default.

### `HttpClient` (`api/HttpClientFactory.kt`)

One `single<HttpClient>` built by `createHttpClient(...)`. The engine is injected
(`OkHttp` on Android, `Darwin` on iOS, `MockEngine` in tests — doc 05).

```kotlin
fun createHttpClient(
    engine: HttpClientEngine,
    json: Json,
    apiEndpoint: ApiEndpoint,
    sessionHolder: SessionHolder,
    contentLanguage: ContentLanguageProvider,
    appConfig: AppConfig,
): HttpClient = HttpClient(engine) {
    expectSuccess = false                                   // status codes are handled by safeRequest

    defaultRequest { url(apiEndpoint.apiUrl) }

    install(ContentNegotiation) { json(json) }

    install(HttpTimeout) {
        connectTimeoutMillis = 15_000
        requestTimeoutMillis = 30_000
    }

    install(HttpRequestRetry) {                             // only idempotent requests are retried
        retryIf(maxRetries = 2) { request, response ->
            request.method == HttpMethod.Get && response.status.value in 500..599
        }
        retryOnExceptionIf(maxRetries = 2) { request, cause ->
            request.method == HttpMethod.Get && cause !is CancellationException
        }
        exponentialDelay()
    }

    install(Logging) {
        logger = object : KtorLogger {            // import io.ktor.client.plugins.logging.Logger as KtorLogger
            override fun log(message: String) = Logger.withTag("Http").d { message }
        }
        level = if (appConfig.isDebug) LogLevel.INFO else LogLevel.NONE
        sanitizeHeader { it == HttpHeaders.Authorization }
    }

    install(createClientPlugin("SessionHeaders") {
        onRequest { request, _ ->
            request.header(HttpHeaders.AcceptLanguage, contentLanguage.current())
            // Only our API gets the token; absolute URLs to other servers never do.
            if (request.url.host == apiEndpoint.host) {
                sessionHolder.authToken.value?.let { request.header(HttpHeaders.Authorization, "Token $it") }
            }
        }
        onResponse { response ->
            // A 401 on an authenticated request means the session is no longer valid (no refresh tokens).
            if (response.status == HttpStatusCode.Unauthorized &&
                response.request.headers[HttpHeaders.Authorization] != null
            ) {
                sessionHolder.onSessionExpired()
            }
        }
    })
}
```

- One shared `single<Json>` (`ignoreUnknownKeys = true`, `explicitNulls = false`,
  `coerceInputValues = true`) is used by the client and by every `CacheDS`.
- Per-request headers are read from injected holders, never from global mutable state
  (`SessionHolder`, `ContentLanguageProvider`, doc 05).
- The API localizes content through `Accept-Language` (see "Content scope" below).
- `defaultRequest` is applied before the `SessionHeaders` plugin's `onRequest`, so `request.url.host` is
  already the API host for relative paths (verified by `HttpClientFactoryTest`).
- `ContentLanguageProvider` lives in `features/nodes/data/` (it reads the selected node), so `api/`
  depends on that one class of the nodes feature.
- `Authorization: Token <api_key>` is the only format the legacy app actually uses
  (`ApiKey <username>:<api_key>` is defined but never called). The legacy app sent it only to the profile
  endpoints (`consumer/`, `provider/`, `profile_image/`); sending it on every request while logged in is
  intended. Verify that public endpoints accept it when the auth feature is ported.
- **Session expiry:** the API has no refresh tokens. A `401` on an authenticated request calls
  `sessionHolder.onSessionExpired()`, which clears the token; `NavigationViewModel` observes it and sends
  the user to login (doc 04). A `401` on login itself carries no `Authorization` header and is just an
  `ApiResult.Error`.

### `ApiResult` and `safeRequest` (`api/ApiWrapper.kt`)

```kotlin
sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>

    sealed interface Failure : ApiResult<Nothing>

    /** The server answered with a non-2xx status. */
    data class Error(
        val code: Int,
        val message: String,                                 // legible message, may be blank
        val fieldErrors: Map<String, List<String>> = emptyMap(),
    ) : Failure

    /** No answer: offline, timeout, DNS, TLS… */
    data class NetworkError(val exception: Throwable) : Failure

    /** The server answered 2xx but the body could not be read (contract change, wrong content type). */
    data class UnexpectedError(val exception: Throwable) : Failure
}

suspend inline fun <reified T> safeRequest(block: () -> HttpResponse): ApiResult<T> = try {
    val response = block()
    if (response.status.isSuccess()) ApiResult.Success(response.body<T>())
    else response.toApiError()
} catch (e: CancellationException) {
    throw e                                                  // never swallow coroutine cancellation
} catch (e: ContentConvertException) {                       // includes Ktor's JsonConvertException
    ApiResult.UnexpectedError(e)
} catch (e: NoTransformationFoundException) {
    ApiResult.UnexpectedError(e)
} catch (e: SerializationException) {
    ApiResult.UnexpectedError(e)
} catch (e: Exception) {
    ApiResult.NetworkError(e)
}

/** Error bodies look like `{"field": ["msg", ...]}` or `{"detail": "msg"}`. */
suspend fun HttpResponse.toApiError(): ApiResult.Error {
    val fieldErrors = try {
        Json.parseToJsonElement(bodyAsText()).jsonObject.toFieldErrors()
    } catch (e: IllegalArgumentException) {                  // not JSON, or not an object
        emptyMap()
    }
    return ApiResult.Error(
        code = status.value,
        message = fieldErrors.values.flatten().joinToString("\n"),
        fieldErrors = fieldErrors,
    )
}

fun JsonObject.toFieldErrors(): Map<String, List<String>> = mapValues { (_, value) ->
    when (value) {
        is JsonArray -> value.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        is JsonPrimitive -> listOfNotNull(value.contentOrNull)
        else -> emptyList()
    }
}

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(data))
    is ApiResult.Failure -> this
}

inline fun <T> ApiResult<T>.onSuccess(block: (T) -> Unit): ApiResult<T> =
    also { if (it is ApiResult.Success) block(it.data) }

inline fun <T> ApiResult<T>.onFailure(block: (ApiResult.Failure) -> Unit): ApiResult<T> =
    also { if (it is ApiResult.Failure) block(it) }
```

`ApiWrapper.kt` is covered by tests (doc 06): success, each failure type, error-body parsing and
cancellation.

### RemoteDS

```kotlin
class ProductsRemoteDS(private val client: HttpClient) {

    suspend fun getProducts(nodeId: Long): ApiResult<List<ProductResponse>> =
        safeRequest { client.get(nodePath(nodeId, "products/")) }

    suspend fun updateProduct(nodeId: Long, id: Int, body: ProductRequest): ApiResult<ProductResponse> =
        safeRequest {
            client.patch(nodePath(nodeId, "products/$id/")) {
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
- Node-scoped resources take `nodeId` as a parameter; the RemoteDS never reads the selected node itself.

---

## Persistence (Room 3)

### Entities and DAOs

The entity is declared in the same file as its DAO. DAOs extend `BaseDao<T>`.

```kotlin
// database/BaseDao.kt
interface BaseDao<T> {
    @Upsert suspend fun upsert(item: T)
    @Upsert suspend fun upsertAll(items: List<T>)
    @Delete suspend fun delete(item: T)
}
```

```kotlin
@Dao
interface ProductsDao : BaseDao<ProductEntity> {

    @Query("SELECT * FROM ProductEntity")
    fun observeProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM ProductEntity WHERE id = :id")
    fun observeProductById(id: Int): Flow<ProductEntity?>

    @Query("SELECT * FROM ProductEntity WHERE id = :id")
    suspend fun getProductById(id: Int): ProductEntity?

    @Query("DELETE FROM ProductEntity WHERE id NOT IN (:ids)")
    suspend fun deleteAllExcept(ids: List<Int>)

    @Query("DELETE FROM ProductEntity")
    suspend fun deleteAll()

    /** Full-list sync: upsert what the server returned and delete what it no longer has. */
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
    val unitPrice: Double?,
)
```

- Naming: `observeX(): Flow<...>` for reactive reads, `getX()` for one-shot `suspend` reads.
- Full-list syncs use `replaceAll` (upsert + delete stale ids) inside `@Transaction`. Unlike
  delete-all-then-insert, unchanged rows are not rewritten and foreign keys are not broken. An empty
  response deletes everything, as expected. The bundled SQLite allows 32 766 bound parameters, far more
  than any MES list.
- Use `@Upsert`, not `@Insert(onConflict = REPLACE)`: `REPLACE` deletes and re-inserts the row, which
  fires cascades.
- Local-only user state that must survive a sync (favourites, "read" flags, notes) goes in a
  **separate entity/DAO** (`EventFav`/`EventFavDao`, `NewsReadEntity`/`NewsReadDao`), so
  `replaceAll` doesn't wipe it. When it refers to node-scoped content, its key includes `nodeId`.
- Lists or nested objects in a column use a `@ColumnTypeConverter` in `database/converters.kt`
  (comma-separated for `List<Int>`, JSON via kotlinx-serialization for objects), registered on `AppDatabase`
  with `@ColumnTypeConverters`. Free-text ids (`List<String>`) use the JSON `StringListConverter`, since no
  separator is safe in them.
- Fields that are only displayed, never queried or filtered (a detail screen's texts, nested lists), can share
  **one nullable JSON column** of a `@Serializable` data-layer class with a default on every field, decoded by a
  lenient converter that returns `null` for a value it cannot read (pattern: `ProviderEntity.details`,
  `ProviderDetailsConverter`). The columns the list reads stay columns. Adding a field later is then a data-class
  change, not a schema bump, and `null` doubles as "stored by an older version, not synced yet": the mapper falls
  back to the column fields and the UI hides what it cannot know.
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

@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

fun getAppDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase = builder
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(Dispatchers.IO)
    .build()
```

- Every schema change bumps `version` and adds an `AutoMigration` with a one-line comment. **Bump `version`
  before the first build with the changed entity**: KSP regenerates `schemas/<version>.json` on every build, so a
  build at the old version overwrites the committed schema of that version, and the `AutoMigration` then sees
  no difference. If it happens, restore the file with `git checkout` and rebuild; `git diff schemas/` must only
  show the new version's file.
  When an auto-migration cannot express the change (renamed or deleted columns/tables), add an
  `AutoMigrationSpec` (`@RenameColumn`, `@DeleteColumn`…) or, as a last resort, a manual `Migration`.
  **Never use destructive migration.**
- Migrations are tested against the committed `schemas/` in two places:
  - `SchemaHistoryTest` (`androidHostTest`) pins each version's `identityHash`. It fails when a committed
    schema changes, which is how the trap above shows up. A new version is pinned in the same change, once its
    entities are final.
  - `AppDatabaseMigrationTest` (`androidDeviceTest`, `room3-testing`'s `MigrationTestHelper`) creates every old
    version from its schema, migrates it to the latest and validates the result. It also opens a migrated
    database with Room and reads it through a DAO. The Room Gradle plugin copies `schemas/` into the device
    test APK's assets (`copyRoomSchemasToAndroidTestAssets…`), so no build setup is needed. It runs on a device
    because `sqlite-bundled` has no host binary in the Android host tests.
  A new version needs no change in `AppDatabaseMigrationTest` (it lists the schemas in its assets). Add a data
  test there when the migration moves or transforms data. The pin catches a rewritten schema; the device test
  alone does not, since the schema and the generated migration are then wrong in the same way.
  A manual upgrade on an emulator (previous build, then this one over it) is only needed when the change also
  depends on the sync filling the new columns, and then only online.
- Room 3 lives in the `androidx.room3` package (`room3-runtime`, `room3-compiler`, Gradle plugin
  `androidx.room3`). `Dispatchers.IO` in `commonMain` needs `import kotlinx.coroutines.IO`.
- `getDatabaseBuilder(...)` is a plain function per platform (`androidMain` takes a `Context`; `iosMain` puts
  the file in `NSDocumentDirectory`).
- Each DAO is exposed to Koin as `single<XDao> { get<AppDatabase>().xDao() }`.

---

## Key-value storage (`ObservableSettings`)

For single objects that don't need queries (selected node, user preferences, cached profile).
Secrets (the session token, member-card credentials) never go here: they go in `SecureStorage` (doc 05).

Every value is stored as **one key**: primitives directly, objects as a JSON string. Each key has a
single owner (its `CacheDS`), which exposes a `Flow` for the UI and a synchronous getter.

```kotlin
@OptIn(ExperimentalSettingsApi::class)
class NodeCacheDS(
    private val settings: ObservableSettings,
    private val json: Json,
) {
    companion object {
        const val SELECTED_NODE = "selected_node"
    }

    val selectedNode: Flow<Node?> =
        settings.getStringOrNullFlow(SELECTED_NODE).map { it?.let(::decode) }

    fun getSelectedNode(): Node? = settings.getStringOrNull(SELECTED_NODE)?.let(::decode)

    fun setSelectedNode(value: Node?) {
        if (value == null) settings.remove(SELECTED_NODE)
        else settings.putString(SELECTED_NODE, json.encodeToString(Node.serializer(), value))
    }

    /** A value written by an older app version that no longer decodes is treated as absent. */
    private fun decode(raw: String): Node? = try {
        json.decodeFromString(Node.serializer(), raw)
    } catch (e: SerializationException) {
        Logger.w(e) { "Discarding unreadable $SELECTED_NODE" }
        null
    }
}
```

- Keys are `const val`s in the companion.
- A nullable value means "absent → remove key". A non-null value returns a default object.
- Flows come from `multiplatform-settings-coroutines` (`getStringOrNullFlow`, `getIntFlow`…).
- Use `CacheDS` for data cached from the server and `LocalDS` for data that is purely local.

---

## Repositories

A repository is a **concrete class** (no interface) that:

1. exposes domain data observed from local storage — `val xs: Flow<List<X>>`, `fun observeX(id): Flow<X?>`,
2. offers one-shot reads when a caller needs them — `suspend fun getXById(id): X?`,
3. syncs remote → local — `suspend fun syncXs(): ApiResult<Unit>`,
4. performs mutations — `suspend fun updateX(x): ApiResult<X>`,
5. clears its data — `suspend fun deleteAll()`.

```kotlin
class ProductsRepository(
    private val productsDao: ProductsDao,
    private val productsRemoteDS: ProductsRemoteDS,
    private val categoriesRepository: CategoriesRepository,
    private val nodesRepository: NodesRepository,
) {

    val products: Flow<List<Product>> =
        combine(productsDao.observeProducts(), categoriesRepository.categories) { products, categories ->
            products.map { it.toDomainProduct(categories) }
        }

    fun observeProduct(id: Int): Flow<Product?> =
        combine(productsDao.observeProductById(id), categoriesRepository.categories) { product, categories ->
            product?.toDomainProduct(categories)
        }

    suspend fun syncProducts(): ApiResult<Unit> {
        val nodeId = nodesRepository.getSelectedNodeId() ?: return ApiResult.Success(Unit) // no node yet
        return productsRemoteDS.getProducts(nodeId)
            .onSuccess { response ->
                // Discard the response if the user switched node while it was in flight.
                if (nodesRepository.getSelectedNodeId() == nodeId) {
                    productsDao.replaceAll(response.map { it.toDbProduct() })
                }
            }
            .onFailure { Logger.e { "syncProducts failed: $it" } }
            .map { }
    }

    suspend fun updateProduct(product: Product): ApiResult<Product> {
        val nodeId = nodesRepository.getSelectedNodeId() ?: error("updateProduct without a selected node")
        return productsRemoteDS.updateProduct(nodeId, product.id, product.toRequest())
            .onSuccess { productsDao.upsert(it.toDbProduct()) }
            .map { it.toDbProduct().toDomainProduct(categoriesRepository.getCategories()) }
    }

    suspend fun deleteAll() = productsDao.deleteAll()
}
```

Rules:

- **Repositories never throw** on network/API failures and never wrap code in `runCatching` to hide
  errors; they return `ApiResult`. (Programming errors may still throw.)
- Repositories may depend on other repositories to enrich domain models (e.g. resolving a tag
  id into a `Tag`). Avoid cycles; if two repositories need each other, extract a use case.
- Node-scoped repositories read the node from `NodesRepository` at the start of each sync and pass it to
  the RemoteDS explicitly.
- In-memory state that isn't in Room (e.g. the current profile) is exposed as
  `private val _xState = MutableStateFlow<X?>(null); val xState: StateFlow<X?> = _xState.asStateFlow()`
  and refreshed with a `loadX()` function after each write.
- Values that are derived from configuration (such as `apiEndpoint.mediaUrl`) are passed to the mapper;
  mappers stay pure.
- A server-side search that is shown but **not stored** (the entities search) is a plain
  `suspend fun search(...): ApiResult<List<X>>` on the repository; it maps with the stored related data
  (`categoriesRepository.getCategories()`) and never writes to Room.
- Payload sizes: the API has no paging for node lists. The largest, `providers/`, is about 1.1 MB for
  215 entities and is downloaded on every sync, like the legacy app. Ktor's timeouts above are enough, and
  `RefreshAllDataUseCase` records each kind of content's failure on its own, so a timeout there never discards
  the news.

### Content scope: territorial node and language

All node content (entities, categories, news, offers) is synced for **one node** and in **one language**
(the API localizes by `Accept-Language`). Room holds only the current scope.

The **content language** is resolved by `ContentLanguageProvider` (common class): the app language from
the `LanguageProvider` platform service (`es` or `eu`) if the selected node lists it in `enabled_langs`,
otherwise `es`. The `HttpClient` and `RefreshAllDataUseCase` both use it.

- The selected node and the visible-node list are persisted by `NodeCacheDS` (keys `selected_node`,
  `nodes`) and exposed by `NodesRepository`; `syncNodes()` refreshes both. The user picks it on
  first launch (`Routes.NodeSelection` is the start destination while no node is selected) and can change
  it later from the menu. There is no default node.
- `RefreshAllDataUseCase` (doc 03) stores the `(nodeId, language)` of the last sync. When the current
  scope differs (node changed in the menu, in-app or system language changed), it **clears every
  node-scoped table first and then resyncs**. One mechanism covers node changes, language changes and
  locale changes made while the app was closed.
- `ChangeNodeUseCase(node)` = `nodesRepository.selectNode(node)` + `refreshAllData()` (and, once push
  notifications are ported, moving the FCM topics `<shortname>_news_<lang>` / `<shortname>_offers_<lang>`).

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
