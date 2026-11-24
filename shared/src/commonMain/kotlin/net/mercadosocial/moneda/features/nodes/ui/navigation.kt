package net.mercadosocial.moneda.features.nodes.ui

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.shared.navigation.Routes
import net.mercadosocial.moneda.shared.navigation.replaceAll

/**
 * The first-launch node page alone, once the onboarding was completed (U15); from the drawer, the home screen shows
 * `ChangeNodeDialog`. [onNodeSelected] runs the node change in an app-wide scope (see NodeSelectionViewModel).
 */
fun EntryProviderScope<NavKey>.nodesEntries(backStack: NavBackStack<NavKey>, onNodeSelected: (Node) -> Unit) {
    entry<Routes.NodeSelection> {
        NodeSelectionScreen(
            onNodeConfirmed = { node ->
                onNodeSelected(node)
                backStack.replaceAll(listOf(Routes.Home))           // back leaves the app; HomeViewModel returns to Entities
            },
        )
    }
}
