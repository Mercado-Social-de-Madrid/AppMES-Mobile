package net.mercadosocial.moneda.features.nodes.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.nodes_empty
import mes_mobile_app.shared.generated.resources.select_mes
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.shared.ui.AppScaffold
import net.mercadosocial.moneda.shared.ui.LoadingIndicator
import net.mercadosocial.moneda.shared.ui.TopBarTitle
import net.mercadosocial.moneda.shared.ui.UnknownErrorView
import net.mercadosocial.moneda.shared.ui.asString
import net.mercadosocial.moneda.theme.AppTheme
import net.mercadosocial.moneda.util.preview_demo_data.node1
import net.mercadosocial.moneda.util.preview_demo_data.node2
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun NodeSelectionScreen(
    viewModel: NodeSelectionViewModel = koinViewModel(),
    onNodeSelected: (Node) -> Unit,
    onBack: (() -> Unit)? = null,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    AppScaffold(title = { TopBarTitle(stringResource(Res.string.select_mes)) }, onBack = onBack) { padding ->
        val error = state.error
        val contentModifier = Modifier.fillMaxSize().padding(padding)
        when {
            state.loading -> LoadingIndicator(enabled = true, modifier = contentModifier)
            error != null -> UnknownErrorView(message = error.asString(), modifier = contentModifier, onRetry = viewModel::onRetry)
            state.nodes.isEmpty() -> UnknownErrorView(message = stringResource(Res.string.nodes_empty), modifier = contentModifier)
            else -> NodeList(
                nodes = state.nodes,
                selectedNodeId = state.selectedNodeId,
                onNodeClick = onNodeSelected,
                modifier = contentModifier,
            )
        }
    }
}

@Composable
fun NodeList(
    nodes: List<Node>,
    selectedNodeId: Long?,
    onNodeClick: (Node) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier) {
        items(nodes, key = { it.id }) { node ->
            val selected = node.id == selectedNodeId
            ListItem(
                headlineContent = { Text(node.name) },
                // Decorative: `selectable` already tells screen readers which node is selected.
                trailingContent = { if (selected) Icon(Icons.Filled.Check, contentDescription = null) },
                modifier = Modifier.selectable(selected = selected, onClick = { onNodeClick(node) }),
            )
            HorizontalDivider()
        }
    }
}

@Preview
@Composable
private fun NodeListPreview() {
    AppTheme { NodeList(nodes = listOf(node1, node2), selectedNodeId = node2.id, onNodeClick = {}) }
}
