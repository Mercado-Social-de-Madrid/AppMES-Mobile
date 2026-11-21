package net.mercadosocial.moneda.features.categories.data

import app.cash.turbine.test
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.nodes.data.NodesRemoteDS
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.fixtures.CATEGORIES_JSON
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.TestEnvironment
import net.mercadosocial.moneda.testutil.respondJson
import net.mercadosocial.moneda.testutil.testApiEndpoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CategoriesRepositoryTest {

    private val madrid = Node(id = 2, name = "Madrid", shortname = "mad", enabledLangs = listOf("es"))
    private val navarra = Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu"))

    private val env = TestEnvironment { respondJson(CATEGORIES_JSON) }
    private val dao = FakeCategoriesDao()
    private val nodesRepository = NodesRepository(NodesRemoteDS(env.client), env.nodeCacheDS, testApiEndpoint)
    private val repository = CategoriesRepository(dao, CategoriesRemoteDS(env.client), nodesRepository)

    @Test
    fun syncStoresTheNodesCategoriesInApiOrder() = runTest {
        nodesRepository.selectNode(madrid)

        assertIs<ApiResult.Success<Unit>>(repository.syncCategories())

        assertEquals("${TEST_BASE_URL}api/v2/nodes/2/categories/", env.requests.single().url.toString())
        repository.categories.test {
            val categories = awaitItem()
            assertEquals(24, categories.size)
            assertEquals(listOf("Agricultura / Ganadería", "Alimentación / Bebidas", "Artes / Diseño"), categories.take(3).map { it.name })
        }
    }

    @Test
    fun failedSyncKeepsStoredCategories() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncCategories()
        env.handler = { respondJson("{}", HttpStatusCode.InternalServerError) }

        assertIs<ApiResult.Error>(repository.syncCategories())
        assertEquals(24, dao.rows.value.size)
    }

    @Test
    fun responseForAPreviousNodeIsDiscarded() = runTest {
        nodesRepository.selectNode(madrid)
        env.handler = {
            nodesRepository.selectNode(navarra)
            respondJson(CATEGORIES_JSON)
        }

        repository.syncCategories()

        assertTrue(dao.rows.value.isEmpty())
    }

    @Test
    fun deleteAllEmptiesTheStorage() = runTest {
        nodesRepository.selectNode(madrid)
        repository.syncCategories()

        repository.deleteAll()

        assertTrue(repository.getCategories().isEmpty())
    }
}
