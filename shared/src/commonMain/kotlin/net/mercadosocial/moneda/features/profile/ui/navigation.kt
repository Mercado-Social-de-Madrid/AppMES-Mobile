package net.mercadosocial.moneda.features.profile.ui

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import net.mercadosocial.moneda.shared.navigation.Routes

/**
 * "Cuenta" (U9), opened from the drawer's account header and the member card's photo, both on the home entry: back and
 * the close after a logout return to it, on the tab it was on (design D7).
 */
fun EntryProviderScope<NavKey>.profileEntries(backStack: NavBackStack<NavKey>) {
    entry<Routes.Profile> {
        ProfileScreen(
            onBack = { backStack.removeLastOrNull() },
            onClose = { backStack.removeLastOrNull() },
        )
    }
}
