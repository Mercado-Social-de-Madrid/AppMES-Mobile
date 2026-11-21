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
import net.mercadosocial.moneda.testutil.testApiEndpoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class NodesRepositoryTest {

    private val env = TestEnvironment { respondJson(NODES_JSON) }
    private val repository = NodesRepository(NodesRemoteDS(env.client), env.nodeCacheDS, testApiEndpoint)

    @Test
    fun syncStoresVisibleNodesInApiOrder() = runTest {
        assertIs<ApiResult.Success<Unit>>(repository.syncNodes())

        assertEquals("${TEST_BASE_URL}api/v2/nodes/", env.requests.single().url.toString())
        repository.nodes.test {
            val nodes = awaitItem()
            assertEquals(listOf("nav", "mad", "larioja", "ara", "mur"), nodes.map { it.shortname })
            val navarra = nodes.first()
            assertEquals(3, navarra.id)
            assertEquals("Navarra", navarra.name)
            assertEquals(listOf("es", "eu"), navarra.enabledLangs)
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
        val node = NodeResponse(id = 2, name = "Madrid", shortname = "mad", visible = true, enabledLangs = null)
            .toDomainNode(testApiEndpoint.mediaUrl)
        assertEquals(listOf("es"), node.enabledLangs)
    }

    @Test
    fun syncRefreshesTheSelectedNodeWithTheMenuFields() = runTest {
        // A node stored before the menu fields existed (Phase 0b) only has the basic ones.
        repository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))

        repository.syncNodes()

        val madrid = repository.getSelectedNode()!!
        assertEquals("https://www.mercadosocial.madrid/", madrid.webpageLink)
        assertEquals("${TEST_BASE_URL}2/info", madrid.infoPageUrl)
        assertEquals("${TEST_BASE_URL}media/logos_redes_sociales/youtube.png", madrid.socialProfiles.first().logoUrl)
    }
}
