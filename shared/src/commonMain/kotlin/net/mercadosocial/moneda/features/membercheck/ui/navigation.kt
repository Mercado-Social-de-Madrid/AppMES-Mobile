package net.mercadosocial.moneda.features.membercheck.ui

import androidx.compose.ui.window.DialogProperties
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import net.mercadosocial.moneda.shared.navigation.Routes
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** The panels set their own width (the screen less 26 dp each side, as AppCompat's dialogs). */
private val dialog = DialogSceneStrategy.dialog(DialogProperties(usePlatformDefaultWidth = false))

/**
 * Member check (U12; design D2): the scanner, the typed-id dialog and the check dialog. The scanner and the typed-id
 * dialog replace themselves with the check, so back from the result returns to the card tab.
 */
fun EntryProviderScope<NavKey>.memberCheckEntries(backStack: NavBackStack<NavKey>) {
    entry<Routes.MemberScanner> {
        MemberScannerScreen(
            onMemberFound = { link -> backStack.replaceLast(Routes.MemberCheck(city = link.city, memberId = link.memberId)) },
            onBack = { backStack.removeLastOrNull() },
        )
    }
    entry<Routes.MemberIdEntry>(metadata = dialog) { route ->
        MemberIdDialog(
            onCheck = { memberId -> backStack.replaceLast(Routes.MemberCheck(city = route.city, memberId = memberId)) },
            onCancel = { backStack.removeLastOrNull() },
        )
    }
    entry<Routes.MemberCheck>(metadata = dialog) { route ->
        MemberCheckDialog(
            // Non-null: Koin cannot inject a null parameter (an invalid link crashed the app on 2026-11-24).
            viewModel = koinViewModel(parameters = { parametersOf(route.city.orEmpty(), route.memberId.orEmpty()) }),
            onClose = { backStack.removeLastOrNull() },
        )
    }
}

/** Swaps the top entry, so the screen below is shown again when the new one closes. */
private fun NavBackStack<NavKey>.replaceLast(route: NavKey) {
    add(route)
    removeAt(size - 2)
}
