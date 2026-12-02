package net.mercadosocial.moneda.features.nodes.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import mes_mobile_app.shared.generated.resources.go_to_entities_list
import mes_mobile_app.shared.generated.resources.intro_start
import net.mercadosocial.moneda.shared.ui.UserMessage
import net.mercadosocial.moneda.shared.ui.legacy.MesButton
import net.mercadosocial.moneda.shared.ui.legacy.MesSnackbarHost
import net.mercadosocial.moneda.shared.ui.legacy.greenGradientBackground
import net.mercadosocial.moneda.shared.ui.legacy.showMesSnackbar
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
 * The onboarding's last page alone (U15 design D4): shown when the onboarding was completed but no node is stored.
 * The same page as the onboarding's (`IntroStartPage`), on the legacy green gradient of `activity_intro`.
 */
@Composable
fun NodeSelectionScreen(
    viewModel: NodeSelectionViewModel = koinViewModel(),
    onNodeConfirmed: (Node) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    NodeConfirmedEffect(viewModel, onNodeConfirmed)
    NodeSelectionContent(
        state = state,
        onNodeTapped = viewModel::onNodeTapped,
        onStartClick = viewModel::onStartClick,
        onRetry = viewModel::onRetry,
        onMessageShown = viewModel::onMessageShown,
    )
}

/** Stateless [NodeSelectionScreen]: the status bar strip, [IntroStartPage] and the legacy messages. */
@Composable
fun NodeSelectionContent(
    state: NodeSelectionViewModel.UiState,
    onNodeTapped: (Node) -> Unit,
    onStartClick: () -> Unit,
    onRetry: () -> Unit,
    onMessageShown: (Long) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    NodeChoiceMessages(state.messages, snackbarHostState, onMessageShown)
    Box(modifier = Modifier.fillMaxSize().greenGradientBackground()) {
        Column(modifier = Modifier.fillMaxSize()) {
            StatusBarStrip()        // the legacy status bar, and room for its white icons
            IntroStartPage(
                state = state,
                onNodeTapped = onNodeTapped,
                onStartClick = onStartClick,
                onRetry = onRetry,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
            )
        }
        MesSnackbarHost(
            snackbarHostState,
            Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
        )
    }
}

/**
 * The legacy intro's last page (`fragment_intro_last_item`): "¿Comenzamos?", the node selector and "¡Comenzar!",
 * centred, 40 dp from the sides; the page scrolls when the nodes do not fit (the legacy list scrolled inside a
 * 350 dp box and clipped its last node). A tap only highlights a node; "¡Comenzar!" confirms it (design D3).
 */
@Composable
fun IntroStartPage(
    state: NodeSelectionViewModel.UiState,
    onNodeTapped: (Node) -> Unit,
    onStartClick: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)          // centred while it fits, scrolling past that
                .padding(horizontal = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                stringResource(Res.string.intro_start),
                style = MaterialTheme.typography.titleMedium,
                color = MesColors.Purple,
                textAlign = TextAlign.Center,
            )
            SelectMesView(state = state, onNodeClick = onNodeTapped, onRetry = onRetry)
            MesButton(
                text = stringResource(Res.string.go_to_entities_list),
                onClick = onStartClick,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

/** Shows the first queued message as the legacy toast and reports it shown (doc 04). */
@Composable
internal fun NodeChoiceMessages(messages: List<UserMessage>, snackbarHostState: SnackbarHostState, onMessageShown: (Long) -> Unit) {
    messages.firstOrNull()?.let { message ->
        val text = message.text.asString()
        LaunchedEffect(message.id) {
            snackbarHostState.showMesSnackbar(text, message.kind)
            onMessageShown(message.id)
        }
    }
}

/** Hands a confirmed node ("¡Comenzar!") to the caller and clears the action (doc 04). */
@Composable
internal fun NodeConfirmedEffect(viewModel: NodeSelectionViewModel, onNodeConfirmed: (Node) -> Unit) {
    val action by viewModel.action.collectAsStateWithLifecycle()
    LaunchedEffect(action) {
        val handled = action
        when (handled) {
            is NodeSelectionViewModel.UiAction.Confirmed -> onNodeConfirmed(handled.node)
            NodeSelectionViewModel.UiAction.None -> return@LaunchedEffect
        }
        viewModel.onActionDone(handled)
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
private fun NodeSelectionContentPreview() {
    AppTheme {
        NodeSelectionContent(
            state = NodeSelectionViewModel.UiState(nodes = listOf(node1, node2), selectedNodeId = node2.id),
            onNodeTapped = {},
            onStartClick = {},
            onRetry = {},
            onMessageShown = {},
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
