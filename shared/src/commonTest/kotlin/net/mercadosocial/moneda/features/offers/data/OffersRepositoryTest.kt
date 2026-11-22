package net.mercadosocial.moneda.features.offers.data

import app.cash.turbine.test
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.nodes.data.NodesRemoteDS
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.fixtures.OFFERS_JSON
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.TestEnvironment
import net.mercadosocial.moneda.testutil.respondJson
import net.mercadosocial.moneda.testutil.testApiEndpoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OffersRepositoryTest {

    private val madrid = Node(id = 2, name = "Madrid", shortname = "mad", enabledLangs = listOf("es"))
    private val navarra = Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu"))

    private val env = TestEnvironment { respondJson(OFFERS_JSON) }
    private val dao = FakeOffersDao()
    private val nodesRepository = NodesRepository(NodesRemoteDS(env.client), env.nodeCacheDS, testApiEndpoint)
    private val repository = OffersRepository(dao, OffersRemoteDS(env.client), nodesRepository, testApiEndpoint)

    @Test
    fun syncStoresEveryOfferOfTheSelectedNodeNewestFirst() = runTest {
        nodesRepository.selectNode(madrid)

        assertIs<ApiResult.Success<Unit>>(repository.syncOffers())

        assertEquals("${TEST_BASE_URL}api/v2/nodes/2/offers/?limit=100", env.requests.single().url.toString())
        repository.offers.test {
            val offers = awaitItem()
            assertEquals(7, offers.size)                                   // current or not: screens filter
            assertEquals("Jabones Mami", offers.first().providerName)
            assertEquals("Títeres Sol y Tierra", offers.last().providerName)
        }
    }

    @Test
    fun offersNoLongerReturnedAreRemoved() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncOffers()
        env.handler = { respondJson("""[]""") }

        repository.syncOffers()

        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun serverErrorKeepsStoredOffers() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncOffers()
        env.handler = { respondJson("{}", HttpStatusCode.NotFound) }

        assertIs<ApiResult.Error>(repository.syncOffers())
        assertEquals(7, dao.rows.value.size)
    }

    @Test
    fun networkFailureKeepsStoredOffers() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncOffers()
        env.handler = { throw IllegalStateException("offline") }

        assertIs<ApiResult.NetworkError>(repository.syncOffers())
        assertEquals(7, dao.rows.value.size)
    }

    @Test
    fun unreadableBodyIsAnUnexpectedErrorAndKeepsStoredOffers() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncOffers()
        env.handler = { respondJson("""{"detail": "not a list"}""") }

        assertIs<ApiResult.UnexpectedError>(repository.syncOffers())
        assertEquals(7, dao.rows.value.size)
    }

    @Test
    fun responseForAPreviousNodeIsDiscarded() = runTest {
        nodesRepository.selectNode(madrid)
        env.handler = {
            nodesRepository.selectNode(navarra)          // the user switches node while Madrid's request is in flight
            respondJson(OFFERS_JSON)
        }

        repository.syncOffers()

        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun noSelectedNodeMeansNothingToSync() = runTest {
        assertIs<ApiResult.Success<Unit>>(repository.syncOffers())
        assertTrue(env.requests.isEmpty())
    }

    @Test
    fun observingOneOfferFollowsTheStorage() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncOffers()

        repository.observeOffer("2b221c9c-0bf0-43f6-a257-f7df5f63b1b2").test {
            assertEquals("Descubre la cosmética natural de JABONES MAMI", awaitItem()?.title)
            env.handler = { respondJson("""[]""") }
            repository.syncOffers()
            assertNull(awaitItem())
        }
    }
}
