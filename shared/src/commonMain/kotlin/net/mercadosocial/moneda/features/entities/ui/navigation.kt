package net.mercadosocial.moneda.features.entities.ui

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.shared.navigation.Routes

/** The entities list is a home tab (`homeEntries`); its detail is pushed above the home screen. */
fun EntryProviderScope<NavKey>.entitiesEntries(backStack: NavBackStack<NavKey>) {
    entry<Routes.EntityDetail> { route ->
        EntityDetailPlaceholderScreen(name = route.name, onBack = { backStack.removeLastOrNull() })
    }
}
