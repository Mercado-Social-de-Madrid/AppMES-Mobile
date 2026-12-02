package net.mercadosocial.moneda.features.push.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** The notification permission as the screen reads it (moko-permissions; Android's `NotGranted` is "ask"). */
enum class NotificationPermission { Granted, NotDetermined, Denied, DeniedAlways }

/**
 * The notification permission request (spec `push-notifications`, "Notification permission"): asked on the Entities
 * tab, the first screen after the intro, through [NotificationPermissionPrompt]. The legacy app asked on its
 * novelties tab (`NoveltiesFragment`), which the app no longer opens first.
 */
class NotificationPermissionViewModel : ViewModel() {

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** [rationale]: the legacy "Permiso de notificaciones" explanation, shown after one refusal. */
    data class UiState(val rationale: Boolean = false)

    private val _action = MutableStateFlow<UiAction>(UiAction.None)
    val action: StateFlow<UiAction> = _action.asStateFlow()

    sealed interface UiAction {
        data object None : UiAction
        data object RequestNotificationPermission : UiAction
    }

    /**
     * The permission when the screen opens: never asked → ask; refused once → the legacy explanation first; granted
     * (always below Android 13) or refused for good → nothing. iOS reports a refusal as refused for good.
     */
    fun onPermissionState(permission: NotificationPermission) {
        when (permission) {
            NotificationPermission.NotDetermined -> _action.value = UiAction.RequestNotificationPermission
            NotificationPermission.Denied -> _state.update { it.copy(rationale = true) }
            NotificationPermission.Granted, NotificationPermission.DeniedAlways -> Unit
        }
    }

    /** "Aceptar" in the explanation: ask the system again. */
    fun onRationaleAccepted() {
        _state.update { it.copy(rationale = false) }
        _action.value = UiAction.RequestNotificationPermission
    }

    /** "Cancelar", or the explanation dismissed. */
    fun onRationaleCancelled() {
        _state.update { it.copy(rationale = false) }
    }

    fun onActionDone(handled: UiAction) {
        _action.compareAndSet(handled, UiAction.None)
    }
}
