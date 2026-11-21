package net.mercadosocial.moneda.features.nodes.ui

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.shared.navigation.Routes
import net.mercadosocial.moneda.shared.navigation.replaceAll

/** [onNodeSelected] runs the node change in an app-wide scope (see NodeSelectionViewModel). */
fun EntryProviderScope<NavKey>.nodesEntries(backStack: NavBackStack<NavKey>, onNodeSelected: (Node) -> Unit) {
    entry<Routes.NodeSelection> {
        NodeSelectionScreen(
            onNodeSelected = { node ->
                onNodeSelected(node)
                backStack.replaceAll(listOf(Routes.Home))           // back leaves the app; HomeViewModel returns to Entities
            },
            onBack = if (backStack.size > 1) ({ backStack.removeLastOrNull() }) else null,
        )
    }
}
