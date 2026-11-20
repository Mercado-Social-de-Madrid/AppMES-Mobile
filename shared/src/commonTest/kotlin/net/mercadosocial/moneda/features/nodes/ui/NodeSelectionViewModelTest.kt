package net.mercadosocial.moneda.features.nodes.ui

import app.cash.turbine.test
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.fixtures.NODES_JSON
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.ViewModelTest
import net.mercadosocial.moneda.testutil.respondJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NodeSelectionViewModelTest : ViewModelTest() {

    private val graph = AppGraph()

    @Test
    fun showsTheVisibleNodesFromTheApi() = runTest {
        val viewModel = NodeSelectionViewModel(graph.nodesRepository)

        viewModel.state.test {
            var state = awaitItem()
            while (state.nodes.isEmpty()) state = awaitItem()
            assertEquals(listOf("Navarra", "Madrid", "La Rioja", "Aragón", "Región de Murcia"), state.nodes.map { it.name })
            assertNull(state.error)
        }
    }

    @Test
    fun failedLoadShowsAnErrorAndRetryLoadsAgain() = runTest {
        graph.env.handler = { respondJson("{}", HttpStatusCode.NotFound) }
        val viewModel = NodeSelectionViewModel(graph.nodesRepository)

        viewModel.state.test {
            var state = awaitItem()
            while (state.error == null) state = awaitItem()
            assertIs<UiError>(state.error)
            assertTrue(state.nodes.isEmpty())

            graph.env.handler = { respondJson(NODES_JSON) }
            viewModel.onRetry()
            while (state.nodes.isEmpty()) state = awaitItem()
            assertNull(state.error)
            assertEquals(5, state.nodes.size)
        }
    }

    @Test
    fun theSelectedNodeIsMarked() = runTest {
        graph.nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))
        val viewModel = NodeSelectionViewModel(graph.nodesRepository)

        viewModel.state.test {
            var state = awaitItem()
            while (state.nodes.isEmpty()) state = awaitItem()
            assertEquals(2L, state.selectedNodeId)
        }
    }
}
