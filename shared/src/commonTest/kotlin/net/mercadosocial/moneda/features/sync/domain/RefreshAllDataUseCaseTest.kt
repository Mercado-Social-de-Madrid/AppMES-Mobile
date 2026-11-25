package net.mercadosocial.moneda.features.sync.domain

import kotlinx.coroutines.CoroutineScope
import net.mercadosocial.moneda.features.push.data.FakePushService
import net.mercadosocial.moneda.features.push.data.PushTopicsLocalDS
import net.mercadosocial.moneda.features.push.domain.PushTopicsSync
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.auth.data.AuthRemoteDS
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.auth.data.SessionCacheDS
import net.mercadosocial.moneda.features.categories.data.CategoriesRemoteDS
import net.mercadosocial.moneda.features.categories.data.CategoriesRepository
import net.mercadosocial.moneda.features.categories.data.FakeCategoriesDao
import net.mercadosocial.moneda.features.entities.data.FakeProvidersDao
import net.mercadosocial.moneda.features.entities.data.ProvidersRemoteDS
import net.mercadosocial.moneda.features.entities.data.ProvidersRepository
import net.mercadosocial.moneda.features.news.data.FakeNewsDao
import net.mercadosocial.moneda.features.news.data.NewsRemoteDS
import net.mercadosocial.moneda.features.news.data.NewsRepository
import net.mercadosocial.moneda.features.nodes.data.NodesRemoteDS
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.nodes.domain.ChangeNodeUseCase
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.features.offers.data.FakeOffersDao
import net.mercadosocial.moneda.features.offers.data.OffersRemoteDS
import net.mercadosocial.moneda.features.offers.data.OffersRepository
import net.mercadosocial.moneda.features.sync.data.SyncCacheDS
import net.mercadosocial.moneda.fixtures.NODES_JSON
import net.mercadosocial.moneda.testutil.TestEnvironment
import net.mercadosocial.moneda.testutil.respondFixture
import net.mercadosocial.moneda.testutil.respondJson
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class RefreshAllDataUseCaseTest {

    private val navarra = Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu"))
    private val madrid = Node(id = 2, name = "Madrid", shortname = "mad", enabledLangs = listOf("es"))

    private val env = TestEnvironment { request -> respondFixture(request) }
    private val newsDao = FakeNewsDao()
    private val categoriesDao = FakeCategoriesDao()
    private val providersDao = FakeProvidersDao()
    private val offersDao = FakeOffersDao()
    private val nodesRepository = NodesRepository(NodesRemoteDS(env.client), env.nodeCacheDS, testApiEndpoint)
    private val newsRepository = NewsRepository(newsDao, NewsRemoteDS(env.client), nodesRepository, testApiEndpoint)
    private val categoriesRepository = CategoriesRepository(categoriesDao, CategoriesRemoteDS(env.client), nodesRepository)
    private val pushService = FakePushService()
    /** Unconfined: the reconcile runs inline, so its topic calls show where in the sync it was requested. */
    private val pushTopicsSync = PushTopicsSync(
        env.nodeCacheDS, env.contentLanguage, PushTopicsLocalDS(env.settings, testJson), pushService,
        CoroutineScope(Dispatchers.Unconfined),
    )
    private val useCase = RefreshAllDataUseCase(
        nodesRepository = nodesRepository,
        newsRepository = newsRepository,
        categoriesRepository = categoriesRepository,
        providersRepository = ProvidersRepository(
            providersDao, ProvidersRemoteDS(env.client), categoriesRepository, nodesRepository, testApiEndpoint,
        ),
        offersRepository = OffersRepository(offersDao, OffersRemoteDS(env.client), nodesRepository, testApiEndpoint),
        syncCacheDS = SyncCacheDS(env.settings, testJson),
        contentLanguage = env.contentLanguage,
        pushTopicsSync = pushTopicsSync,
    )

    private val authRepository = AuthRepository(AuthRemoteDS(env.client), SessionCacheDS(env.settings, testJson), env.sessionHolder, testApiEndpoint)

    private fun newsRequests() = env.requests.filter { it.url.encodedPath.contains("/news/") }

    @Test
    fun syncsNodesThenTheSelectedNodesNewsCategoriesEntitiesAndOffers() = runTest {
        nodesRepository.selectNode(navarra)

        assertTrue(useCase().isEmpty())

        assertEquals(
            listOf(
                "/api/v2/nodes/", "/api/v2/nodes/3/news/", "/api/v2/nodes/3/categories/", "/api/v2/nodes/3/providers/",
                "/api/v2/nodes/3/offers/",
            ),
            env.requests.map { it.url.encodedPath },
        )
        assertEquals(7, newsDao.rows.value.size)
        assertEquals(24, categoriesDao.rows.value.size)
        assertEquals(7, providersDao.rows.value.size)
        assertEquals(7, offersDao.rows.value.size, "every offer is stored, current or not")
    }

    @Test
    fun offersFailingAloneLeaveTheRestUpdated() = runTest {
        nodesRepository.selectNode(madrid)
        useCase()
        env.handler = { request ->
            if (request.url.encodedPath.endsWith("/offers/")) respondJson("{}", HttpStatusCode.NotFound)
            else respondFixture(request)
        }
        newsDao.deleteAll()

        val failures = useCase()

        assertIs<ApiResult.Error>(failures.single())
        assertEquals(setOf(SyncedContent.Offers), useCase.syncStateFlow.value.failures.keys)
        assertEquals(7, newsDao.rows.value.size, "the news is stored although the offers failed")
        assertEquals(7, offersDao.rows.value.size, "the stored offers stay")
    }

    @Test
    fun eachKindOfContentFailsOnItsOwn() = runTest {
        nodesRepository.selectNode(madrid)
        useCase()
        env.handler = { request ->
            if (request.url.encodedPath.endsWith("/providers/")) respondJson("{}", HttpStatusCode.NotFound)
            else respondFixture(request)
        }
        newsDao.deleteAll()

        val failures = useCase()

        assertIs<ApiResult.Error>(failures.single())
        assertEquals(setOf(SyncedContent.Providers), useCase.syncStateFlow.value.failures.keys)
        assertEquals(7, newsDao.rows.value.size, "the news is stored although the entities failed")
        assertEquals(7, providersDao.rows.value.size, "the stored entities stay")
    }

    @Test
    fun scopeChangeAlsoClearsCategoriesEntitiesAndOffers() = runTest {
        nodesRepository.selectNode(madrid)
        useCase()
        val started = CompletableDeferred<Unit>()
        env.handler = { started.complete(Unit); awaitCancellation() }

        val job = launch { ChangeNodeUseCase(nodesRepository, useCase, authRepository)(navarra) }
        started.await()

        assertTrue(categoriesDao.rows.value.isEmpty())
        assertTrue(providersDao.rows.value.isEmpty())
        assertTrue(offersDao.rows.value.isEmpty())
        job.cancelAndJoin()
    }

    @Test
    fun languageChangeClearsStoredContentBeforeSyncing() = runTest {
        nodesRepository.selectNode(navarra)
        useCase()
        env.languageProvider.current = "eu"
        env.handler = { request ->
            if (request.url.encodedPath.endsWith("/nodes/")) respondJson(NODES_JSON)
            else respondJson("{}", HttpStatusCode.NotFound)
        }

        val failures = useCase()

        assertEquals(4, failures.size)
        assertEquals(
            setOf(SyncedContent.News, SyncedContent.Categories, SyncedContent.Providers, SyncedContent.Offers),
            useCase.syncStateFlow.value.failures.keys,
        )
        assertEquals("eu", newsRequests().last().headers[HttpHeaders.AcceptLanguage])
        assertTrue(newsDao.rows.value.isEmpty(), "Spanish news must be deleted when the content language changes")
        assertTrue(categoriesDao.rows.value.isEmpty())
        assertTrue(providersDao.rows.value.isEmpty())
        assertTrue(offersDao.rows.value.isEmpty())
    }

    @Test
    fun sameScopeKeepsStoredContentWhenTheSyncFails() = runTest {
        nodesRepository.selectNode(madrid)
        useCase()
        env.handler = { respondJson("{}", HttpStatusCode.NotFound) }

        useCase()

        assertEquals(7, newsDao.rows.value.size)
        assertEquals(24, categoriesDao.rows.value.size)
        assertEquals(7, providersDao.rows.value.size)
    }

    @Test
    fun appLanguageNotEnabledByTheNodeKeepsTheScope() = runTest {
        nodesRepository.selectNode(madrid)
        useCase()
        env.languageProvider.current = "eu"                       // Madrid only enables "es" → content stays "es"
        env.handler = { respondJson("{}", HttpStatusCode.NotFound) }

        useCase()

        assertEquals(7, newsDao.rows.value.size)
    }

    @Test
    fun syncsNeverOverlap() = runTest {
        nodesRepository.selectNode(madrid)
        var running = 0
        var maxRunning = 0
        env.handler = { request ->
            running++
            maxRunning = maxOf(maxRunning, running)
            delay(30)
            running--
            respondFixture(request)
        }

        listOf(async { useCase() }, async { useCase() }).awaitAll()

        assertEquals(1, maxRunning)
        assertEquals(10, env.requests.size)                  // 5 requests per sync, one sync after the other
        assertEquals(7, newsDao.rows.value.size)
    }

    @Test
    fun syncingFlagIsResetWhenTheSyncIsCancelled() = runTest {
        nodesRepository.selectNode(madrid)
        val started = CompletableDeferred<Unit>()
        env.handler = { started.complete(Unit); awaitCancellation() }

        val job = launch { useCase() }
        started.await()
        assertTrue(useCase.syncStateFlow.value.syncing)
        job.cancelAndJoin()

        assertFalse(useCase.syncStateFlow.value.syncing)
    }

    @Test
    fun selectedNodeDataIsRefreshedFromTheNodeList() = runTest {
        nodesRepository.selectNode(navarra.copy(name = "Old name", enabledLangs = listOf("es")))

        useCase()

        val refreshed = nodesRepository.getSelectedNode()!!
        assertEquals(navarra.name, refreshed.name)
        assertEquals(navarra.enabledLangs, refreshed.enabledLangs)
    }

    @Test
    fun changingNodeHidesThePreviousNodesNewsBeforeAnyRequest() = runTest {
        nodesRepository.selectNode(madrid)
        useCase()
        val started = CompletableDeferred<Unit>()
        env.handler = { started.complete(Unit); awaitCancellation() }

        val job = launch { ChangeNodeUseCase(nodesRepository, useCase, authRepository)(navarra) }
        started.await()                                            // first request (nodes/) is in flight

        assertTrue(newsDao.rows.value.isEmpty(), "Madrid's news must be gone while Navarra's sync runs")
        job.cancelAndJoin()
    }

    @Test
    fun changingNodeWhileASyncRunsHidesThePreviousNodesNewsAtOnce() = runTest {
        nodesRepository.selectNode(madrid)
        useCase()
        val madridSyncInFlight = CompletableDeferred<Unit>()
        env.handler = { request ->
            when {
                request.url.encodedPath.endsWith("/nodes/") -> respondJson(NODES_JSON)
                request.url.encodedPath.contains("/nodes/2/") -> { madridSyncInFlight.complete(Unit); awaitCancellation() }
                else -> respondFixture(request)
            }
        }
        val runningSync = launch { useCase() }                      // e.g. the start-up sync on a slow network
        madridSyncInFlight.await()

        val change = launch { ChangeNodeUseCase(nodesRepository, useCase, authRepository)(navarra) }
        withContext(Dispatchers.Default) {                         // real time: must not wait for the running sync
            withTimeout(2_000) { newsDao.rows.first { it.isEmpty() } }
        }

        runningSync.cancelAndJoin()
        change.join()
        assertEquals("/api/v2/nodes/3/news/", newsRequests().last().url.encodedPath)
        assertEquals(7, newsDao.rows.value.size)
    }

    @Test
    fun reselectingTheSameNodeKeepsItsContent() = runTest {
        nodesRepository.selectNode(madrid)
        useCase()
        env.handler = { respondJson("{}", HttpStatusCode.NotFound) }

        ChangeNodeUseCase(nodesRepository, useCase, authRepository)(madrid)

        assertEquals(7, newsDao.rows.value.size)
    }

    @Test
    fun changingNodeSelectsAndSyncsTheNewNode() = runTest {
        nodesRepository.selectNode(madrid)
        useCase()

        ChangeNodeUseCase(nodesRepository, useCase, authRepository)(navarra)

        assertEquals(3, nodesRepository.getSelectedNodeId())
        assertEquals("/api/v2/nodes/3/news/", newsRequests().last().url.encodedPath)
    }

    @Test
    fun theTopicsAreReconciledRightAfterTheNodesStepBeforeTheNews() = runTest {
        nodesRepository.selectNode(navarra)
        val requestsAtEachTopicCall = mutableListOf<List<String>>()
        pushService.onCall = { requestsAtEachTopicCall += env.requests.map { it.url.encodedPath } }

        useCase()

        assertEquals(listOf("+nav_news_es", "+nav_offers_es"), pushService.calls.filter { it.startsWith("+") })
        assertTrue(requestsAtEachTopicCall.all { it == listOf("/api/v2/nodes/") }, "after the nodes, before the news")
    }

    @Test
    fun theTopicsAreReconciledEvenWhenTheNodesStepFails() = runTest {
        nodesRepository.selectNode(madrid)
        env.handler = { request ->
            if (request.url.encodedPath == "/api/v2/nodes/") respondJson("{}", HttpStatusCode.InternalServerError)
            else respondFixture(request)
        }

        assertIs<ApiResult.Error>(useCase().first())

        assertEquals(listOf("+mad_news_es", "+mad_offers_es"), pushService.calls.filter { it.startsWith("+") })
    }

    @Test
    fun eachSyncRequestsOneReconcile() = runTest {
        nodesRepository.selectNode(madrid)
        pushService.failing = setOf("mad_news_es")      // never stored, so every reconcile retries it exactly once

        useCase()
        useCase()
        useCase()

        assertEquals(3, pushService.calls.count { it == "+mad_news_es" })
    }
}
