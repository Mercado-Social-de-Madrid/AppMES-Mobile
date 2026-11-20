package net.mercadosocial.moneda.features.nodes.data

import app.cash.turbine.test
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.fixtures.NODES_JSON
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.testutil.TestEnvironment
import net.mercadosocial.moneda.testutil.respondJson
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class NodesRepositoryTest {

    private val env = TestEnvironment { respondJson(NODES_JSON) }
    private val repository = NodesRepository(NodesRemoteDS(env.client), env.nodeCacheDS)

    @Test
    fun syncStoresVisibleNodesInApiOrder() = runTest {
        assertIs<ApiResult.Success<Unit>>(repository.syncNodes())

        assertEquals("${TEST_BASE_URL}api/v2/nodes/", env.requests.single().url.toString())
        repository.nodes.test {
            val nodes = awaitItem()
            assertEquals(listOf("nav", "mad", "larioja", "ara", "mur"), nodes.map { it.shortname })
            assertEquals(Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu")), nodes.first())
        }
    }

    @Test
    fun failedSyncKeepsTheStoredList() = runTest {
        repository.syncNodes()
        env.handler = { respondJson("""{"detail": "down"}""", HttpStatusCode.NotFound) }

        assertIs<ApiResult.Error>(repository.syncNodes())
        repository.nodes.test { assertEquals(5, awaitItem().size) }
    }

    @Test
    fun selectedNodeIsPersisted() = runTest {
        assertNull(repository.getSelectedNodeId())
        val madrid = Node(id = 2, name = "Madrid", shortname = "mad", enabledLangs = listOf("es"))

        repository.selectNode(madrid)

        assertEquals(2, repository.getSelectedNodeId())
        assertEquals(madrid, NodeCacheDS(env.settings, net.mercadosocial.moneda.testutil.testJson).getSelectedNode())
    }

    @Test
    fun missingEnabledLangsMeansSpanishOnly() {
        val node = NodeResponse(id = 2, name = "Madrid", shortname = "mad", visible = true, enabledLangs = null).toDomainNode()
        assertEquals(listOf("es"), node.enabledLangs)
    }
}
