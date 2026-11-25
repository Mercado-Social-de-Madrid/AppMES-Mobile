package net.mercadosocial.moneda.features.push.ui

import androidx.compose.ui.window.DialogProperties
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import net.mercadosocial.moneda.features.push.domain.PushTarget
import net.mercadosocial.moneda.features.push.domain.PushType
import net.mercadosocial.moneda.shared.navigation.Routes

/** The panel sets its own width (the screen less 26 dp each side, as AppCompat's dialogs). */
private val dialog = DialogSceneStrategy.dialog(DialogProperties(usePlatformDefaultWidth = false))

/** The item a push opens. */
fun PushTarget.detailRoute(): Routes = when (type) {
    PushType.News -> Routes.NewsDetail(id)
    PushType.Offer -> Routes.OfferDetail(id)
}

/**
 * Shows a push received with the app open over the current screen. A push that arrives while another push dialog is
 * shown replaces it (spec "Push received with the app open"), so back never walks through stale dialogs.
 */
fun MutableList<NavKey>.showPushDialog(route: Routes.PushDialog) {
    if (lastOrNull() is Routes.PushDialog) this[lastIndex] = route else add(route)
}

/**
 * Push notifications (U17): the dialog of a push received with the app open, over the screen below. "Ver … completa"
 * replaces it with the item's detail, so back from the detail returns to that screen; "Cerrar" and back close it.
 */
fun EntryProviderScope<NavKey>.pushEntries(backStack: NavBackStack<NavKey>) {
    entry<Routes.PushDialog>(metadata = dialog) { route ->
        PushDialog(
            push = route.push,
            onSeeFull = {
                backStack.add(route.push.target.detailRoute())
                backStack.remove(route)
            },
            onClose = { backStack.remove(route) },
        )
    }
}
