package net.mercadosocial.moneda.features.entities.data

import app.cash.turbine.test
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.categories.data.CategoriesRemoteDS
import net.mercadosocial.moneda.features.categories.data.CategoriesRepository
import net.mercadosocial.moneda.features.categories.data.FakeCategoriesDao
import net.mercadosocial.moneda.features.entities.domain.BenefitInfo
import net.mercadosocial.moneda.features.entities.domain.Provider
import net.mercadosocial.moneda.features.nodes.data.NodesRemoteDS
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.fixtures.CATEGORIES_JSON
import net.mercadosocial.moneda.fixtures.PROVIDERS_JSON
import net.mercadosocial.moneda.fixtures.PROVIDER_DETAILS_JSON
import net.mercadosocial.moneda.fixtures.PROVIDERS_SEARCH_JSON
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.TestEnvironment
import net.mercadosocial.moneda.testutil.respondJson
import net.mercadosocial.moneda.testutil.testApiEndpoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ProvidersRepositoryTest {

    private val madrid = Node(id = 2, name = "Madrid", shortname = "mad", enabledLangs = listOf("es"))
    private val navarra = Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu"))

    private val env = TestEnvironment { request ->
        when {
            request.url.encodedPath.endsWith("/categories/") -> respondJson(CATEGORIES_JSON)
            request.url.parameters.isEmpty() -> respondJson(PROVIDERS_JSON)
            else -> respondJson(PROVIDERS_SEARCH_JSON)
        }
    }
    private val dao = FakeProvidersDao()
    private val nodesRepository = NodesRepository(NodesRemoteDS(env.client), env.nodeCacheDS, testApiEndpoint)
    private val categoriesRepository = CategoriesRepository(FakeCategoriesDao(), CategoriesRemoteDS(env.client), nodesRepository)
    private val repository = ProvidersRepository(dao, ProvidersRemoteDS(env.client), categoriesRepository, nodesRepository, testApiEndpoint)

    private val HttpRequestData.providerRequests get() = url.encodedPath.endsWith("/providers/")
    private fun lastProvidersRequest() = env.requests.last { it.providerRequests }

    @Test
    fun syncStoresTheActiveEntitiesJoinedWithTheirCategories() = runTest {
        nodesRepository.selectNode(madrid)
        categoriesRepository.syncCategories()

        assertIs<ApiResult.Success<Unit>>(repository.syncProviders())

        assertEquals("${TEST_BASE_URL}api/v2/nodes/2/providers/", lastProvidersRequest().url.toString())
        repository.providers.test {
            val providers = awaitItem()
            assertEquals(7, providers.size)                                  // the inactive one is not stored
            assertEquals("Alimentación / Bebidas", providers.first { it.name == "3 Letras PAN" }.categoriesText)
        }
    }

    @Test
    fun categoriesStoredLaterAreJoinedToo() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncProviders()

        repository.providers.test {
            assertEquals("", awaitItem().first { it.name == "3 Letras PAN" }.categoriesText)
            categoriesRepository.syncCategories()
            assertEquals("Alimentación / Bebidas", awaitItem().first { it.name == "3 Letras PAN" }.categoriesText)
        }
    }

    @Test
    fun deactivatedEntityIsRemovedOnTheNextSync() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncProviders()
        env.handler = { respondJson(PROVIDERS_JSON.replace("\"is_active\": true", "\"is_active\": false")) }

        repository.syncProviders()

        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun failedSyncKeepsStoredEntities() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncProviders()
        env.handler = { respondJson("{}", HttpStatusCode.BadGateway) }

        assertIs<ApiResult.Error>(repository.syncProviders())
        assertEquals(7, dao.rows.value.size)
    }

    @Test
    fun responseForAPreviousNodeIsDiscarded() = runTest {
        nodesRepository.selectNode(madrid)
        env.handler = {
            nodesRepository.selectNode(navarra)
            respondJson(PROVIDERS_JSON)
        }

        repository.syncProviders()

        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun searchSendsTheTrimmedTextAndReturnsActiveResultsInServerOrderWithoutStoringThem() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncProviders()
        val stored = dao.rows.value

        val result = repository.search(text = "  pan ", categoryIds = emptySet())

        val url = lastProvidersRequest().url
        assertEquals("pan", url.parameters["search"])
        assertNull(url.parameters["categories__in"])
        assertIs<ApiResult.Success<List<Provider>>>(result)
        assertEquals(listOf("Librecoop", "Sirem Wild", "Hola Por Qué", "Agresta"), result.data.map { it.name })
        assertEquals(stored, dao.rows.value)
    }

    @Test
    fun searchSendsTheCategoriesCommaSeparatedAndNoBlankText() = runTest {
        nodesRepository.selectNode(madrid)

        repository.search(text = " ", categoryIds = linkedSetOf("a", "b"))

        val url = lastProvidersRequest().url
        assertEquals("a,b", url.parameters["categories__in"])
        assertNull(url.parameters["search"])
        assertEquals("nodes/2/providers/", url.encodedPath.substringAfter("api/v2/"))
    }

    @Test
    fun searchResultsGetTheStoredCategories() = runTest {
        nodesRepository.selectNode(madrid)
        categoriesRepository.syncCategories()

        val result = repository.search(text = "pan", categoryIds = emptySet())

        assertIs<ApiResult.Success<List<Provider>>>(result)
        assertEquals("Informática / Electrónica", result.data.first().categoriesText)
    }

    @Test
    fun failedSearchIsReturned() = runTest {
        nodesRepository.selectNode(madrid)
        env.handler = { throw IllegalStateException("offline") }

        assertIs<ApiResult.NetworkError>(repository.search(text = "pan", categoryIds = emptySet()))
    }

    @Test
    fun deleteAllEmptiesTheStorage() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncProviders()

        repository.deleteAll()

        assertTrue(dao.rows.value.isEmpty())
    }

    // --- detail (U4) ---

    private val crudoId = "72cd9665-b000-4630-a07e-f2a4fba2cf3f"

    @Test
    fun detailOfAStoredEntity() = runTest {
        nodesRepository.selectNode(madrid)
        env.handler = { respondJson(PROVIDER_DETAILS_JSON) }
        repository.syncProviders()

        repository.observeProviderDetail(crudoId).test {
            val detail = awaitItem()!!
            assertEquals("Crudo", detail.name)
            assertIs<BenefitInfo.Active>(detail.benefit)
            assertEquals(4, detail.offers.size)
        }
    }

    @Test
    fun detailOfAnEntityNotStoredIsNull() = runTest {
        repository.observeProviderDetail("missing").test {
            assertNull(awaitItem())
        }
    }

    @Test
    fun detailFollowsSyncs() = runTest {
        nodesRepository.selectNode(madrid)
        env.handler = { respondJson(PROVIDER_DETAILS_JSON) }
        repository.syncProviders()

        repository.observeProviderDetail(crudoId).test {
            assertIs<BenefitInfo.Active>(awaitItem()!!.benefit)
            env.handler = { respondJson(PROVIDER_DETAILS_JSON.replace("\"active\": true,\n      \"benefit_for_members\"", "\"active\": false,\n      \"benefit_for_members\"")) }
            repository.syncProviders()
            assertEquals(BenefitInfo.None, awaitItem()!!.benefit)                 // the benefit was deactivated
            env.handler = { respondJson("[]") }
            repository.syncProviders()
            assertNull(awaitItem())                                               // removed by the server
        }
    }
}
