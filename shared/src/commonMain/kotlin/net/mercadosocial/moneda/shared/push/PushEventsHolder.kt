package net.mercadosocial.moneda.shared.push

import kotlin.concurrent.Volatile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import net.mercadosocial.moneda.features.push.domain.PushMessage
import net.mercadosocial.moneda.features.push.domain.PushTarget

/**
 * Pushes waiting for the UI (design D1), like `DeepLinkHolder`: fed by `KmpNotifierPushService`'s listeners, which
 * the platforms call on any thread, and consumed by `NavigationViewModel` with compare-and-clear, so a consumed event
 * is not shown again when the ViewModel collects anew (rotation, language change).
 */
class PushEventsHolder {

    private val _foreground = MutableStateFlow<PushMessage?>(null)
    /** A push received with the app open: the legacy dialog. */
    val foreground: StateFlow<PushMessage?> = _foreground.asStateFlow()

    private val _opened = MutableStateFlow<PushTarget?>(null)
    /** A notification the user tapped: the item's detail. */
    val opened: StateFlow<PushTarget?> = _opened.asStateFlow()

    /**
     * Whether the app's UI is started (`Navigation` sets it from a `LifecycleStartEffect`). A push that arrives while
     * it is not, is posted as a notification instead of a dialog (design D5).
     */
    @Volatile
    var uiStarted: Boolean = false

    fun onForeground(message: PushMessage) {
        _foreground.value = message
    }

    /**
     * A tap. Both platforms report a tapped notification as a received push first (KMPNotifier's tap handling), so a
     * dialog still waiting for the same item is dropped: the tap opens the detail only.
     */
    fun onOpened(target: PushTarget) {
        _foreground.update { if (it?.target == target) null else it }
        _opened.value = target
    }

    fun consumeForeground(message: PushMessage) {
        _foreground.compareAndSet(message, null)
    }

    fun consumeOpened(target: PushTarget) {
        _opened.compareAndSet(target, null)
    }
}
