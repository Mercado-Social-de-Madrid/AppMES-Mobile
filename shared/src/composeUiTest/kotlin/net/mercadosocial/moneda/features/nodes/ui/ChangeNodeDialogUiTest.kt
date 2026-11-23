package net.mercadosocial.moneda.features.nodes.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.node1
import net.mercadosocial.moneda.util.preview_demo_data.node2
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `node-selection`, "Changing the node": the drawer's dialog (Spanish texts). */
@OptIn(ExperimentalTestApi::class)
class ChangeNodeDialogUiTest {

    private val state = NodeSelectionViewModel.UiState(nodes = listOf(node1, node2), selectedNodeId = node2.id)

    @Test
    fun theDialogWarnsAndSelectsANode() = runComposeUiTest {
        val selected = mutableListOf<String>()
        setContent {
            AppTheme { ChangeNodeDialogContent(state, onNodeSelected = { selected += it.name }, onRetry = {}, onDismiss = {}) }
        }

        onNodeWithText("Selecciona Mercado Social").assertExists()
        onNodeWithText("al cambiar de Mercado Social se cerrará la sesión", substring = true).assertExists()
        onNodeWithText("MADRID").assertIsSelected()
        onNodeWithText("NAVARRA").assertIsNotSelected().performClick()

        assertEquals(listOf("Navarra"), selected)
    }

    @Test
    fun backClosesTheDialog() = runComposeUiTest {
        var dismissed = 0
        setContent { AppTheme { ChangeNodeDialogContent(state, onNodeSelected = {}, onRetry = {}, onDismiss = { dismissed++ }) } }

        onNodeWithText("ATRÁS").performClick()

        assertEquals(1, dismissed)
    }

    @Test
    fun firstLaunchSelectorShowsTheNodes() = runComposeUiTest {
        val selected = mutableListOf<String>()
        setContent {
            AppTheme { SelectMesView(NodeSelectionViewModel.UiState(nodes = listOf(node1, node2)), onNodeClick = { selected += it.name }, onRetry = {}) }
        }

        onNodeWithText("MADRID").assertIsNotSelected().performClick()

        assertEquals(listOf("Madrid"), selected)
    }
}
