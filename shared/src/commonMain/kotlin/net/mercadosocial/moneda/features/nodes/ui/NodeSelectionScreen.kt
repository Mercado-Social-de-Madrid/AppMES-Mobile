package net.mercadosocial.moneda.features.nodes.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.change_social_market_warning
import mes_mobile_app.shared.generated.resources.dialog_back
import mes_mobile_app.shared.generated.resources.nodes_empty
import mes_mobile_app.shared.generated.resources.select_mes
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.shared.ui.UnknownErrorView
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.shared.ui.legacy.MesAlertDialog
import net.mercadosocial.moneda.shared.ui.legacy.MesProgress
import net.mercadosocial.moneda.shared.ui.legacy.NodeButton
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.theme.MesColors
import net.mercadosocial.moneda.util.preview_demo_data.node1
import net.mercadosocial.moneda.util.preview_demo_data.node2
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import net.mercadosocial.moneda.shared.ui.legacy.StatusBarStrip

/**
 * First launch (design D4 of `ui-legacy-parity`): the legacy intro's last page (`fragment_intro_last_item`), with
 * the node selector of `view_select_mes` centred on `grey_info`. Tapping a node selects it and opens the home
 * screen, as before.
 */
@Composable
fun NodeSelectionScreen(
    viewModel: NodeSelectionViewModel = koinViewModel(),
    onNodeSelected: (Node) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Column(modifier = Modifier.fillMaxSize().background(MesColors.GreyInfo)) {
        StatusBarStrip()        // the legacy status bar, and room for its white icons
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 40.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            SelectMesView(state = state, onNodeClick = onNodeSelected, onRetry = viewModel::onRetry)
        }
    }
}

/**
 * From the drawer (legacy `DialogSelectMES` + `view_dialog_change_social_market`): the node selector in a dialog,
 * the purple warning that a change logs the user out, and "ATRÁS". The node list scrolls inside the dialog.
 */
@Composable
fun ChangeNodeDialog(
    onNodeSelected: (Node) -> Unit,
    onDismiss: () -> Unit,
    viewModel: NodeSelectionViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChangeNodeDialogContent(state = state, onNodeSelected = onNodeSelected, onRetry = viewModel::onRetry, onDismiss = onDismiss)
}

/** Stateless [ChangeNodeDialog]. */
@Composable
fun ChangeNodeDialogContent(
    state: NodeSelectionViewModel.UiState,
    onNodeSelected: (Node) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    MesAlertDialog(
        onDismissRequest = onDismiss,
        dismissText = stringResource(Res.string.dialog_back),
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Column(
                    modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    SelectMesView(state = state, onNodeClick = onNodeSelected, onRetry = onRetry)
                }
                Text(
                    text = stringResource(Res.string.change_social_market_warning),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MesColors.Purple,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 10.dp),
                )
            }
        },
    )
}

/** Legacy `view_select_mes`: "Selecciona Mercado Social" (15 sp), then the progress, the error or the node buttons. */
@Composable
fun SelectMesView(
    state: NodeSelectionViewModel.UiState,
    onNodeClick: (Node) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            stringResource(Res.string.select_mes),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.Black,
            textAlign = TextAlign.Center,
        )
        val error = state.error
        when {
            state.loading -> MesProgress(modifier = Modifier.padding(top = 15.dp), size = 40.dp)
            error != null -> UnknownErrorView(message = error.asString(), onRetry = onRetry)
            state.nodes.isEmpty() -> UnknownErrorView(message = stringResource(Res.string.nodes_empty))
            else -> NodeList(nodes = state.nodes, selectedNodeId = state.selectedNodeId, onNodeClick = onNodeClick)
        }
    }
}

/** The legacy `row_mes_item` buttons, one per node, the selected one green. */
@Composable
fun NodeList(
    nodes: List<Node>,
    selectedNodeId: Long?,
    onNodeClick: (Node) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(top = 15.dp).heightIn(min = 0.dp).selectableGroup(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        nodes.forEach { node ->
            NodeButton(name = node.name, selected = node.id == selectedNodeId, onClick = { onNodeClick(node) })
        }
    }
}

@Preview
@Composable
private fun SelectMesPreview() {
    AppTheme {
        SelectMesView(
            state = NodeSelectionViewModel.UiState(nodes = listOf(node1, node2), selectedNodeId = node2.id),
            onNodeClick = {},
            onRetry = {},
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview
@Composable
private fun ChangeNodeDialogPreview() {
    AppTheme {
        ChangeNodeDialogContent(
            state = NodeSelectionViewModel.UiState(nodes = listOf(node1, node2), selectedNodeId = node2.id),
            onNodeSelected = {},
            onRetry = {},
            onDismiss = {},
        )
    }
}
