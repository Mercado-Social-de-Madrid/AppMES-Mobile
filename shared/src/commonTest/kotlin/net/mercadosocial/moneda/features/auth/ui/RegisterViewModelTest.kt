package net.mercadosocial.moneda.features.auth.ui

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.auth.ui.register.RegisterViewModel
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.ViewModelTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Spec `registration`, "Registration links". */
class RegisterViewModelTest : ViewModelTest() {

    private val graph = AppGraph()

    @Test
    fun bothLinks() = runTest {
        graph.nodesRepository.selectNode(
            Node(id = 2, name = "Madrid", shortname = "mad", registerConsumerUrl = "https://example.org/c", registerProviderUrl = "https://example.org/p"),
        )

        RegisterViewModel(graph.nodesRepository).state.test {
            var state = awaitItem()
            while (state.consumerUrl == null) state = awaitItem()
            assertEquals("https://example.org/c", state.consumerUrl)
            assertEquals("https://example.org/p", state.providerUrl)
        }
    }

    @Test
    fun anInvalidOrMissingLinkHidesItsButton() = runTest {
        graph.nodesRepository.selectNode(
            Node(id = 3, name = "Navarra", shortname = "nav", registerConsumerUrl = "example.org/c", registerProviderUrl = "no es un enlace"),
        )

        RegisterViewModel(graph.nodesRepository).state.test {
            var state = awaitItem()
            while (state.consumerUrl == null) state = awaitItem()
            assertEquals("https://example.org/c", state.consumerUrl)              // a bare host gets https://
            assertNull(state.providerUrl)
        }
    }
}
