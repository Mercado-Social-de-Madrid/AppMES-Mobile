package net.mercadosocial.moneda.features.auth.ui

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.shared.navigation.Routes

fun EntryProviderScope<NavKey>.authEntries(backStack: NavBackStack<NavKey>) {
    entry<Routes.Login> {
        LoginPlaceholderScreen(onBack = if (backStack.size > 1) ({ backStack.removeLastOrNull() }) else null)
    }
}
