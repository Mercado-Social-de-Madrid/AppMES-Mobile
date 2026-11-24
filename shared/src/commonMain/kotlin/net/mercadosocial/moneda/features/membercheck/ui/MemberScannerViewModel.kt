package net.mercadosocial.moneda.features.membercheck.ui

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.invalid_link
import net.mercadosocial.moneda.api.ApiEndpoint
import net.mercadosocial.moneda.features.membercheck.domain.MemberLink
import net.mercadosocial.moneda.features.membercheck.domain.MemberLinkResult
import net.mercadosocial.moneda.features.membercheck.domain.parseMemberLink
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.UserMessage

/**
 * The scanner screen (spec `member-check`, "Scan a member's QR code"; design D4): a member card code of this instance
 * closes it and starts the check; any other code says "El enlace no es válido", once per distinct code (the camera
 * reads the same code many times a second), and scanning goes on.
 */
class MemberScannerViewModel(private val apiEndpoint: ApiEndpoint) : ViewModel() {

    data class UiState(val messages: List<UserMessage> = emptyList())

    sealed interface UiAction {
        data object None : UiAction
        data class Check(val link: MemberLink) : UiAction
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _action = MutableStateFlow<UiAction>(UiAction.None)
    val action: StateFlow<UiAction> = _action.asStateFlow()

    private var lastRejected: String? = null

    /** Called by the scanner for every code it reads; true stops scanning. */
    fun onCode(text: String): Boolean = when (val result = parseMemberLink(text, apiEndpoint.publicUrl)) {
        is MemberLinkResult.Valid -> {
            _action.value = UiAction.Check(result.link)
            true
        }
        else -> {
            if (text != lastRejected) {
                lastRejected = text
                _state.update { it.copy(messages = it.messages + UserMessage(UiError.Resource(Res.string.invalid_link))) }
            }
            false
        }
    }

    fun onMessageShown(id: Long) = _state.update { s -> s.copy(messages = s.messages.filterNot { it.id == id }) }

    fun onActionDone(handled: UiAction) {
        _action.compareAndSet(handled, UiAction.None)
    }
}
