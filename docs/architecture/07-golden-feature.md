# 07 — Golden feature

The **News** feature is the golden feature: a list and a detail screen, scoped to the selected
territorial node and synced from the API into Room. Every snippet below is the compiled code of
`features/news/` (imports omitted), validated in Phase 0b (OpenSpec change `validate-spec-with-news-feature`)
by unit tests, the architecture checks and a run on an Android emulator against the live API.
When you create a feature, copy this structure and rename.

> **Since U6** (`migrate-offers`) the app lists the news inside `features/highlighted/` (merged with the
> offers, `HighlightedViewModel` / `HighlightedScreen`), so `news/ui/list/` and its test no longer exist, and
> the date helpers moved from `news/domain/NewsFormatting.kt` to `util/ApiDates.kt`. The list snippets below
> stay as the pattern for a list with one source; `features/highlighted/` is the pattern for a list that
> combines several repositories.

```
features/news/
├── data/
│   ├── NewsDao.kt              # + NewsEntity
│   ├── NewsRemoteDS.kt         # + NewsResponse
│   ├── NewsRepository.kt
│   └── data_mappers.kt
├── domain/
│   ├── News.kt
│   └── NewsFormatting.kt       # pure helpers (dates, links) — only when the feature needs them
└── ui/
    ├── navigation.kt           # newsEntries(backStack)
    ├── list/
    │   ├── NewsScreen.kt
    │   └── NewsViewModel.kt
    └── detail/
        ├── NewsDetailScreen.kt
        └── NewsDetailViewModel.kt
util/preview_demo_data/news.kt
commonTest/.../features/news/
├── data/  FakeNewsDao.kt, NewsMappersTest.kt, NewsRepositoryTest.kt
├── domain/ NewsFormattingTest.kt, WebUrlTest.kt
└── ui/    list/NewsViewModelTest.kt, detail/NewsDetailViewModelTest.kt
commonTest/.../fixtures/NewsFixture.kt   # JSON captured from the live API
```

Things specific to News that a copy may not need: `syncStateFlow` in the list ViewModel (the list's
loading/error states depend on the app-wide sync), the HTML converter, and `NewsFormatting.kt`.

## domain/News.kt

```kotlin
package net.mercadosocial.moneda.features.news.domain

/** A news item published by the selected node ("Noticia del MES"). */
data class News(
    val id: String,
    val title: String,
    val shortDescription: String,
    val descriptionHtml: String,
    val bannerUrl: String? = null,
    val publishedDate: LocalDateTime? = null,
    val moreInfoText: String? = null,
    val moreInfoUrl: String? = null,
) {
    companion object {
        fun emptyNews() = News(id = "", title = "", shortDescription = "", descriptionHtml = "")
    }

    /** `dd/MM/yyyy`, empty when the API date could not be read. */
    val publishedDateText: String
        get() = publishedDate?.let(::formatDate).orEmpty()

    /** The more-info link as an openable web URL, or null when it is not a web address. */
    val moreInfoWebUrl: String?
        get() = toWebUrlOrNull(moreInfoUrl)
}
```

## domain/NewsFormatting.kt

```kotlin
package net.mercadosocial.moneda.features.news.domain

/** Parses the API's `published_date` (ISO local date-time, e.g. `2026-11-19T11:55:32.057658`). */
fun parseApiDate(raw: String): LocalDateTime? = try {
    LocalDateTime.parse(raw)
} catch (e: IllegalArgumentException) {
    null
}

/** `dd/MM/yyyy`, as the legacy app shows dates. */
fun formatDate(date: LocalDateTime): String {
    val day = date.day.toString().padStart(2, '0')
    val month = date.month.ordinal.plus(1).toString().padStart(2, '0')
    return "$day/$month/${date.year}"
}
```

Generic link rules used by several features live in `util/`: `toWebUrlOrNull(raw)` (`util/WebUrls.kt`,
the legacy `WebUtils.isValidLink` rule: `http(s)` kept, a bare host gets `https://`, anything else is
rejected), `mailtoUri`, and the map links in `util/MapUris.kt`. `News.moreInfoWebUrl` imports it. The
API date helpers above (`parseApiDate`, `parseApiLocalDate`, `formatDate`) now live in `util/ApiDates.kt`.

## data/NewsRemoteDS.kt

```kotlin
package net.mercadosocial.moneda.features.news.data

class NewsRemoteDS(private val client: HttpClient) {

    /** `limit` is sent for parity with the legacy app; the API currently returns every item anyway. */
    suspend fun getNews(nodeId: Long): ApiResult<List<NewsResponse>> =
        safeRequest {
            client.get(nodePath(nodeId, "news/")) { parameter("limit", 100) }
        }
}

@Serializable
data class NewsResponse(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("short_description") val shortDescription: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("banner_image") val bannerImage: String? = null,
    @SerialName("published_date") val publishedDate: String,
    @SerialName("more_info_text") val moreInfoText: String? = null,
    @SerialName("more_info_url") val moreInfoUrl: String? = null,
)
```

## data/NewsDao.kt

```kotlin
package net.mercadosocial.moneda.features.news.data

@Dao
interface NewsDao : BaseDao<NewsEntity> {

    /** Newest first: ISO-8601 local date-times sort correctly as text. */
    @Query("SELECT * FROM NewsEntity ORDER BY publishedDate DESC")
    fun observeNews(): Flow<List<NewsEntity>>

    @Query("SELECT * FROM NewsEntity WHERE id = :id")
    fun observeNewsById(id: String): Flow<NewsEntity?>

    @Query("DELETE FROM NewsEntity WHERE id NOT IN (:ids)")
    suspend fun deleteAllExcept(ids: List<String>)

    @Query("DELETE FROM NewsEntity")
    suspend fun deleteAll()

    /** Full-list sync: upsert what the server returned and delete what it no longer has. */
    @Transaction
    suspend fun replaceAll(items: List<NewsEntity>) {
        upsertAll(items)
        deleteAllExcept(items.map { it.id })
    }
}

@Entity
data class NewsEntity(
    @PrimaryKey val id: String,
    val title: String,
    val shortDescription: String,
    val description: String,
    val bannerImage: String?,
    val publishedDate: String,
    val moreInfoText: String?,
    val moreInfoUrl: String?,
)
```

## data/data_mappers.kt

```kotlin
package net.mercadosocial.moneda.features.news.data

fun NewsResponse.toDbNews(): NewsEntity = NewsEntity(
    id = id,
    title = title,
    shortDescription = shortDescription.orEmpty(),
    description = description.orEmpty(),
    bannerImage = bannerImage?.takeIf { it.isNotBlank() },
    publishedDate = publishedDate,
    moreInfoText = moreInfoText,
    moreInfoUrl = moreInfoUrl,
)

fun NewsEntity.toDomainNews(mediaUrl: String): News = News(
    id = id,
    title = title,
    shortDescription = htmlToString(shortDescription).trim(),
    descriptionHtml = description,
    bannerUrl = bannerImage?.let { if (it.startsWith("http")) it else mediaUrl + it },
    publishedDate = parseApiDate(publishedDate),
    moreInfoText = moreInfoText,
    moreInfoUrl = moreInfoUrl,
)
```

## data/NewsRepository.kt

```kotlin
package net.mercadosocial.moneda.features.news.data

class NewsRepository(
    private val newsDao: NewsDao,
    private val newsRemoteDS: NewsRemoteDS,
    private val nodesRepository: NodesRepository,
    private val apiEndpoint: ApiEndpoint,
) {

    /** News of the selected node, newest first. */
    val news: Flow<List<News>> =
        newsDao.observeNews().map { list -> list.map { it.toDomainNews(apiEndpoint.mediaUrl) } }

    fun observeNews(id: String): Flow<News?> =
        newsDao.observeNewsById(id).map { it?.toDomainNews(apiEndpoint.mediaUrl) }

    suspend fun syncNews(): ApiResult<Unit> {
        val nodeId = nodesRepository.getSelectedNodeId() ?: return ApiResult.Success(Unit) // no node yet
        return newsRemoteDS.getNews(nodeId)
            .onSuccess { response ->
                // Discard the response if the user switched node while it was in flight.
                if (nodesRepository.getSelectedNodeId() == nodeId) {
                    newsDao.replaceAll(response.map { it.toDbNews() })
                }
            }
            .onFailure { Logger.e { "syncNews failed: $it" } }
            .map { }
    }

    suspend fun deleteAll() = newsDao.deleteAll()
}
```

## ui/list/NewsViewModel.kt

```kotlin
package net.mercadosocial.moneda.features.news.ui.list

/**
 * Stored news of the selected node. Loading and error are shown only while nothing is stored; stored news
 * is always shown, whatever the last sync did (spec `news`, "News list states").
 */
class NewsViewModel(
    newsRepository: NewsRepository,
    private val refreshAllData: RefreshAllDataUseCase,
) : ViewModel() {

    val state: StateFlow<UiState> =
        combine(newsRepository.news, refreshAllData.syncStateFlow) { news, sync ->
            val nothingStored = news.isEmpty()
            UiState(
                loading = nothingStored && sync.syncing,
                news = news,
                error = if (nothingStored && !sync.syncing) sync.failures[SyncedContent.News]?.toUiError() else null,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    data class UiState(
        val loading: Boolean = false,
        val news: List<News> = emptyList(),
        val error: UiError? = null,
    ) {
        val isEmpty: Boolean get() = !loading && error == null && news.isEmpty()
    }

    fun onRetry() {
        viewModelScope.launch { refreshAllData() }
    }
}
```

## ui/list/NewsScreen.kt

```kotlin
package net.mercadosocial.moneda.features.news.ui.list

/** The node's news; shown as the home screen's "Highlighted" tab until offers join it (U6). */
@Composable
fun NewsScreen(
    viewModel: NewsViewModel = koinViewModel(),
    onNewsClick: (News) -> Unit,
    onMenu: (() -> Unit)? = null,
    contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.highlighted)) },
        onMenu = onMenu,
        contentWindowInsets = contentWindowInsets,
    ) { padding ->
        val error = state.error
        val contentModifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.loading -> LoadingIndicator(enabled = true, modifier = contentModifier)
            error != null -> UnknownErrorView(message = error.asString(), modifier = contentModifier, onRetry = viewModel::onRetry)
            state.isEmpty -> UnknownErrorView(message = stringResource(Res.string.news_empty), modifier = contentModifier)
            else -> NewsList(news = state.news, onNewsClick = onNewsClick, modifier = contentModifier)
        }
    }
}

@Composable
fun NewsList(
    news: List<News>,
    onNewsClick: (News) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(news, key = { it.id }) { item ->
            NewsItem(news = item, onClick = { onNewsClick(item) })
        }
    }
}

@Composable
fun NewsItem(news: News, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        if (news.bannerUrl != null) {
            AsyncImage(
                model = news.bannerUrl,
                contentDescription = null, // decorative: the title is right below
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(160.dp),
            )
        }
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(news.title, style = MaterialTheme.typography.titleMedium)
            Text(news.publishedDateText, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text(news.shortDescription, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Preview
@Composable
private fun NewsListPreview() {
    AppTheme { NewsList(news = listOf(news1, news2), onNewsClick = {}) }
}
```

## ui/detail/NewsDetailViewModel.kt

```kotlin
package net.mercadosocial.moneda.features.news.ui.detail

class NewsDetailViewModel(
    private val id: String,
    newsRepository: NewsRepository,
) : ViewModel() {

    private val messages = MutableStateFlow<List<UserMessage>>(emptyList())

    val state: StateFlow<UiState> =
        combine(newsRepository.observeNews(id), messages) { news, messages ->
            UiState(loading = false, news = news, messages = messages)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    private val _action = MutableStateFlow<UiAction>(UiAction.None)
    val action: StateFlow<UiAction> = _action.asStateFlow()

    data class UiState(
        val loading: Boolean = false,
        val news: News? = null,
        val messages: List<UserMessage> = emptyList(),
    ) {
        val notFound: Boolean get() = !loading && news == null
    }

    sealed interface UiAction {
        data object None : UiAction
        data class OpenLink(val url: String) : UiAction
    }

    fun onMoreInfoClick() {
        val news = state.value.news ?: return
        val url = news.moreInfoWebUrl
        if (url != null) _action.value = UiAction.OpenLink(url)
        else messages.update { it + UserMessage(UiError.Resource(Res.string.invalid_link)) }
    }

    fun onMessageShown(id: Long) = messages.update { list -> list.filterNot { it.id == id } }

    fun onActionDone(handled: UiAction) {
        _action.compareAndSet(handled, UiAction.None)
    }
}
```

## ui/detail/NewsDetailScreen.kt

```kotlin
package net.mercadosocial.moneda.features.news.ui.detail

@Composable
fun NewsDetailScreen(
    viewModel: NewsDetailViewModel = koinViewModel(),
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val action by viewModel.action.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(action) {
        val handled = action
        when (handled) {
            is NewsDetailViewModel.UiAction.OpenLink -> uriHandler.openUri(handled.url)
            NewsDetailViewModel.UiAction.None -> return@LaunchedEffect
        }
        viewModel.onActionDone(handled)
    }

    state.messages.firstOrNull()?.let { message ->
        val text = message.text.asString()
        LaunchedEffect(message.id) {
            snackbarHostState.showSnackbar(text)
            viewModel.onMessageShown(message.id)
        }
    }

    AppScaffold(
        title = { TopBarTitle(stringResource(Res.string.news_mes)) },
        onBack = onBack,
        snackbarHostState = snackbarHostState,
    ) { padding ->
        val news = state.news
        val contentModifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.loading -> LoadingIndicator(enabled = true, modifier = contentModifier)
            news == null -> UnknownErrorView(message = stringResource(Res.string.news_not_found), modifier = contentModifier)
            else -> NewsDetailContent(news = news, onMoreInfoClick = viewModel::onMoreInfoClick, modifier = contentModifier)
        }
    }
}

@Composable
fun NewsDetailContent(news: News, onMoreInfoClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = remember(news.descriptionHtml) { htmlToAnnotatedString(news.descriptionHtml) }
    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        if (news.bannerUrl != null) {
            AsyncImage(
                model = news.bannerUrl,
                contentDescription = null, // decorative: the title is right below
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxWidth().height(220.dp),
            )
        }
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(news.title, style = MaterialTheme.typography.headlineSmall)
            Text(news.publishedDateText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(description, style = MaterialTheme.typography.bodyLarge)
            news.moreInfoText?.let { text ->
                Button(onClick = onMoreInfoClick, modifier = Modifier.fillMaxWidth()) { Text(text) }
            }
        }
    }
}

@Preview
@Composable
private fun NewsDetailContentPreview() {
    AppTheme { NewsDetailContent(news = news1, onMoreInfoClick = {}) }
}
```

## ui/navigation.kt

```kotlin
package net.mercadosocial.moneda.features.news.ui

// The list is not a route: it is the body of the home screen's "Highlighted" tab (features/home), which
// pushes Routes.NewsDetail. A list that is its own destination gets an entry here like the detail.
fun EntryProviderScope<NavKey>.newsEntries(backStack: NavBackStack<NavKey>) {
    entry<Routes.NewsDetail> { route ->
        NewsDetailScreen(
            viewModel = koinViewModel(parameters = { parametersOf(route.id) }),
            onBack = { backStack.removeLastOrNull() },
        )
    }
}
```

## util/preview_demo_data/news.kt

```kotlin
package net.mercadosocial.moneda.util.preview_demo_data

val news1 = News.emptyNews().copy(
    id = "96",
    title = "MESticio de invierno: reserva el 10 de diciembre",
    shortDescription = "La fiesta con la que la red cierra el año. Jueves 10 de diciembre.",
    descriptionHtml = "<p>Hay una noche al a&ntilde;o en que la red deja las reuniones y se junta a <strong>brindar</strong>.</p>",
    publishedDate = LocalDateTime(2026, 11, 19, 11, 55),
    moreInfoText = "Reserva la fecha",
    moreInfoUrl = "https://www.mercadosocial.madrid/",
)

val news2 = News.emptyNews().copy(
    id = "95",
    title = "Presentación del video Autoconsumo en bloques de pisos",
    shortDescription = "Desde el Grupo Local de Madrid y el MES te invitamos a la presentación.",
    publishedDate = LocalDateTime(2026, 11, 12, 9, 1),
)
```

## Wiring

```kotlin
// database/AppDatabase.kt — bump version and add an AutoMigration with a comment for every new entity
entities = [NewsEntity::class, ...]
abstract fun newsDao(): NewsDao

// di.kt — dataModule
// --- news ---
single<NewsDao> { get<AppDatabase>().newsDao() }
singleOf(::NewsRemoteDS)
singleOf(::NewsRepository)

// di.kt — viewModelsModule
viewModelOf(::NewsViewModel)
viewModelOf(::NewsDetailViewModel)

// shared/navigation/Routes.kt
@Serializable data class NewsDetail(val id: String) : Routes
// ...and in navSavedStateConfiguration:
subclass(Routes.NewsDetail::class, Routes.NewsDetail.serializer())

// features/home/ui/HomeScreen.kt — a feature whose list is a home tab plugs its screen in here
HomeTab.Highlighted -> NewsScreen(onNewsClick = onNewsClick, onMenu = openDrawer, contentWindowInsets = tabContentInsets)

// shared/navigation/Navigation.kt — inside entryProvider { }
newsEntries(backStack)

// features/sync/domain/RefreshAllDataUseCase.kt
add(newsRepository.syncNews())                 // in invoke()
newsRepository.deleteAll()                     // in clearIfScopeChanged(): node content
```

## Tests (`commonTest`)

Repositories and ViewModels run on the real `HttpClient` (`createHttpClient` over a `MockEngine`) with
JSON captured from the live API; DAOs are interfaces, so they are replaced by an in-memory fake.
`testutil/TestEnvironment` builds the client and the storage; `testutil/AppGraph` wires the whole data
layer for ViewModel tests, which extend `ViewModelTest` (sets `Dispatchers.Main`).


```kotlin
package net.mercadosocial.moneda.features.news.data

/** In-memory NewsDao: same ordering as the real query; `replaceAll` is inherited from the interface. */
class FakeNewsDao : NewsDao {
    val rows = MutableStateFlow<List<NewsEntity>>(emptyList())

    override fun observeNews(): Flow<List<NewsEntity>> = rows.map { list -> list.sortedByDescending { it.publishedDate } }
    override fun observeNewsById(id: String): Flow<NewsEntity?> = rows.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun upsert(item: NewsEntity) = upsertAll(listOf(item))
    override suspend fun upsertAll(items: List<NewsEntity>) =
        rows.update { old -> (old.associateBy { it.id } + items.associateBy { it.id }).values.toList() }
    override suspend fun delete(item: NewsEntity) = rows.update { list -> list.filterNot { it.id == item.id } }
    override suspend fun deleteAllExcept(ids: List<String>) = rows.update { list -> list.filter { it.id in ids } }
    override suspend fun deleteAll() = rows.update { emptyList() }
}
```

```kotlin
class NewsRepositoryTest {

    private val madrid = Node(id = 2, name = "Madrid", shortname = "mad", enabledLangs = listOf("es"))
    private val navarra = Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu"))

    private val env = TestEnvironment { respondJson(NEWS_JSON) }
    private val dao = FakeNewsDao()
    private val nodesRepository = NodesRepository(NodesRemoteDS(env.client), env.nodeCacheDS, testApiEndpoint)
    private val repository = NewsRepository(dao, NewsRemoteDS(env.client), nodesRepository, testApiEndpoint)

    @Test
    fun syncStoresTheSelectedNodesNewsNewestFirst() = runTest {
        nodesRepository.selectNode(madrid)

        assertIs<ApiResult.Success<Unit>>(repository.syncNews())

        assertEquals("${TEST_BASE_URL}api/v2/nodes/2/news/?limit=100", env.requests.single().url.toString())
        repository.news.test {
            assertEquals(listOf("96", "95", "81", "53", "2", "4", "19"), awaitItem().map { it.id })
        }
    }

    @Test
    fun itemsNoLongerReturnedAreRemoved() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncNews()
        env.handler = { respondJson("""[]""") }

        repository.syncNews()

        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun failedSyncKeepsStoredNews() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncNews()
        env.handler = { respondJson("{}", HttpStatusCode.NotFound) }

        assertIs<ApiResult.Error>(repository.syncNews())
        assertEquals(7, dao.rows.value.size)
    }

    @Test
    fun responseForAPreviousNodeIsDiscarded() = runTest {
        nodesRepository.selectNode(madrid)
        env.handler = {
            nodesRepository.selectNode(navarra)          // the user switches node while Madrid's request is in flight
            respondJson(NEWS_JSON)
        }

        repository.syncNews()

        assertTrue(dao.rows.value.isEmpty())
    }
    // … (full file: NewsRepositoryTest.kt)
}
```
