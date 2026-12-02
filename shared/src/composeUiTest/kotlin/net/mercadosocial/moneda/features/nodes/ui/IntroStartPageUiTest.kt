package net.mercadosocial.moneda.features.nodes.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.select_market
import net.mercadosocial.moneda.shared.ui.MessageKind
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.UserMessage
import net.mercadosocial.moneda.shared.ui.legacy.mesSnackbarTag
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.node1
import net.mercadosocial.moneda.util.preview_demo_data.node2
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Specs `onboarding` "Completing the onboarding" and `node-selection` "Selecting a node": the first-launch node page
 * (Spanish texts), alone or as the onboarding's last page. node1 is Navarra, node2 Madrid.
 */
@OptIn(ExperimentalTestApi::class)
class IntroStartPageUiTest {

    @Test
    fun showsTheTitleTheNodesAndTheButton() = runComposeUiTest {
        setContent { AppTheme { content(NodeSelectionViewModel.UiState(nodes = listOf(node1, node2))) } }

        onNodeWithText("¿Comenzamos?").assertExists()
        onNodeWithText("Selecciona Mercado Social").assertExists()
        onNodeWithText("MADRID").assertExists()
        onNodeWithText("NAVARRA").assertExists()
        onNodeWithText("¡Comenzar!").assertExists()
    }

    @Test
    fun aTapHighlightsAndDoesNotStart() = runComposeUiTest {
        var state by mutableStateOf(NodeSelectionViewModel.UiState(nodes = listOf(node1, node2)))
        var starts = 0
        setContent {
            AppTheme {
                content(state, onNodeTapped = { state = state.copy(selectedNodeId = it.id) }, onStartClick = { starts++ })
            }
        }

        onNodeWithText("NAVARRA").assertIsNotSelected().performClick()

        onNodeWithText("NAVARRA").assertIsSelected()
        onNodeWithText("MADRID").assertIsNotSelected()
        assertEquals(0, starts)
    }

    @Test
    fun startIsForwarded() = runComposeUiTest {
        var starts = 0
        setContent {
            AppTheme { content(NodeSelectionViewModel.UiState(nodes = listOf(node1, node2), selectedNodeId = node1.id), onStartClick = { starts++ }) }
        }

        onNodeWithText("¡Comenzar!").performClick()

        assertEquals(1, starts)
    }

    @Test
    fun theSelectMarketMessageIsShownAsTheLegacyToast() = runComposeUiTest {
        val message = UserMessage(UiError.Resource(Res.string.select_market), kind = MessageKind.Neutral)
        val shown = mutableListOf<Long>()
        setContent {
            AppTheme {
                content(NodeSelectionViewModel.UiState(nodes = listOf(node1, node2), messages = listOf(message)), onMessageShown = { shown += it })
            }
        }

        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag(mesSnackbarTag(MessageKind.Neutral))).fetchSemanticsNodes().isNotEmpty() }
        onNodeWithText("Selecciona el mercado al que quieres acceder").assertExists()
        waitUntil(timeoutMillis = 10_000) { shown.isNotEmpty() }                 // the short snackbar ends, and the queue moves on
        assertEquals(listOf(message.id), shown)
    }

    @androidx.compose.runtime.Composable
    private fun content(
        state: NodeSelectionViewModel.UiState,
        onNodeTapped: (net.mercadosocial.moneda.features.nodes.domain.Node) -> Unit = {},
        onStartClick: () -> Unit = {},
        onMessageShown: (Long) -> Unit = {},
    ) = NodeSelectionContent(state, onNodeTapped = onNodeTapped, onStartClick = onStartClick, onRetry = {}, onMessageShown = onMessageShown)
}
