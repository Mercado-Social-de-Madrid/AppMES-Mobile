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
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.select_market
import net.mercadosocial.moneda.shared.ui.MessageKind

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

    // --- First launch: choose, then confirm (U15, design D3) ---

    @Test
    fun aTapHighlightsWithoutStoring() = runTest {
        graph.nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))
        val viewModel = NodeSelectionViewModel(graph.nodesRepository)

        viewModel.state.test {
            var state = awaitItem()
            while (state.nodes.isEmpty()) state = awaitItem()
            viewModel.onNodeTapped(state.nodes.first { it.name == "Navarra" })
            assertEquals(3L, awaitItem().selectedNodeId)
            assertEquals(2L, graph.nodesRepository.getSelectedNodeId())       // nothing stored yet
            assertEquals(NodeSelectionViewModel.UiAction.None, viewModel.action.value)
        }
    }

    @Test
    fun startWithoutANodeQueuesTheLegacyMessage() = runTest {
        val viewModel = NodeSelectionViewModel(graph.nodesRepository)

        viewModel.state.test {
            var state = awaitItem()
            while (state.nodes.isEmpty()) state = awaitItem()
            viewModel.onStartClick()
            state = awaitItem()
            val message = state.messages.single()
            assertEquals(UiError.Resource(Res.string.select_market), message.text)
            assertEquals(MessageKind.Neutral, message.kind)
            assertEquals(NodeSelectionViewModel.UiAction.None, viewModel.action.value)

            viewModel.onMessageShown(message.id)
            assertTrue(awaitItem().messages.isEmpty())
        }
    }

    @Test
    fun startWithATappedNodeConfirmsIt() = runTest {
        val viewModel = NodeSelectionViewModel(graph.nodesRepository)

        viewModel.state.test {
            var state = awaitItem()
            while (state.nodes.isEmpty()) state = awaitItem()
            val navarra = state.nodes.first { it.name == "Navarra" }
            viewModel.onNodeTapped(navarra)
            awaitItem()
            viewModel.onStartClick()
            val action = viewModel.action.value
            assertEquals(NodeSelectionViewModel.UiAction.Confirmed(navarra), action)

            viewModel.onActionDone(action)
            assertEquals(NodeSelectionViewModel.UiAction.None, viewModel.action.value)
            assertNull(graph.nodesRepository.getSelectedNodeId())             // the caller stores it
        }
    }

    @Test
    fun startWithTheStoredNodeConfirmsIt() = runTest {
        graph.nodesRepository.selectNode(Node(id = 2, name = "Madrid", shortname = "mad"))
        val viewModel = NodeSelectionViewModel(graph.nodesRepository)

        viewModel.state.test {
            var state = awaitItem()
            while (state.nodes.isEmpty()) state = awaitItem()
            viewModel.onStartClick()
            val confirmed = viewModel.action.value as NodeSelectionViewModel.UiAction.Confirmed
            assertEquals(2L, confirmed.node.id)
        }
    }

    @Test
    fun aStoredNodeMissingFromTheListIsNotConfirmed() = runTest {
        // A stored node the API no longer lists as visible (id 99) is highlighted by nothing on screen.
        graph.nodesRepository.selectNode(Node(id = 99, name = "Gone", shortname = "gone"))
        val viewModel = NodeSelectionViewModel(graph.nodesRepository)

        viewModel.state.test {
            var state = awaitItem()
            while (state.nodes.isEmpty()) state = awaitItem()
            viewModel.onStartClick()
            assertEquals(1, awaitItem().messages.size)
            assertEquals(NodeSelectionViewModel.UiAction.None, viewModel.action.value)
        }
    }
}
