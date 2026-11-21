package net.mercadosocial.moneda.features.news.data

import app.cash.turbine.test
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.nodes.data.NodesRemoteDS
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.fixtures.NEWS_JSON
import net.mercadosocial.moneda.testutil.TestEnvironment
import net.mercadosocial.moneda.testutil.respondJson
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
    fun unreadableBodyIsAnUnexpectedErrorAndKeepsStoredNews() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncNews()
        env.handler = { respondJson("""{"detail": "not a list"}""") }     // 200 with a body that is not news

        assertIs<ApiResult.UnexpectedError>(repository.syncNews())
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

    @Test
    fun noSelectedNodeMeansNothingToSync() = runTest {
        assertIs<ApiResult.Success<Unit>>(repository.syncNews())
        assertTrue(env.requests.isEmpty())
    }

    @Test
    fun observingOneItemFollowsTheStorage() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncNews()

        repository.observeNews("96").test {
            assertEquals("MESticio de invierno: reserva el 10 de diciembre", awaitItem()?.title)
            repository.deleteAll()
            assertNull(awaitItem())
        }
    }
}
