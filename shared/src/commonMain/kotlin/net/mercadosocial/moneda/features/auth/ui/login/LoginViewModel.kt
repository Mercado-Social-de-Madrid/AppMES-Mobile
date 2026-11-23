package net.mercadosocial.moneda.features.auth.ui.login

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.access_data_incorrect
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.UserMessage
import net.mercadosocial.moneda.shared.ui.toUiError
import net.mercadosocial.moneda.util.MailAppLauncher

/** Login and password reset (spec `session`; legacy `LoginPresenter`). The typed e-mail survives process death. */
class LoginViewModel(
    private val savedState: SavedStateHandle,
    private val authRepository: AuthRepository,
    private val mailAppLauncher: MailAppLauncher,
) : ViewModel() {

    companion object {
        const val EMAIL = "email"
        const val RESET_EMAIL = "reset_email"
    }

    sealed interface ResetDialog {
        /** "Remember password": asks for the e-mail. */
        data object AskEmail : ResetDialog
        /** The reset was sent: offers to open the mail app. */
        data object Sent : ResetDialog
    }

    data class UiState(
        val email: String = "",
        val password: String = "",
        val emailMissing: Boolean = false,
        val passwordMissing: Boolean = false,
        val loading: Boolean = false,
        val resetDialog: ResetDialog? = null,
        val resetEmail: String = "",
        val messages: List<UserMessage> = emptyList(),
    )

    sealed interface UiAction {
        data object None : UiAction
        /** The session is stored: leave the login screen for the home screen. */
        data object LoggedIn : UiAction
    }

    /** Not in [SavedStateHandle]: a password is never written to the saved state. */
    private val password = MutableStateFlow("")
    private val missing = MutableStateFlow(false to false)
    private val loading = MutableStateFlow(false)
    private val resetDialog = MutableStateFlow<ResetDialog?>(null)
    private val messages = MutableStateFlow<List<UserMessage>>(emptyList())

    private val fields = combine(
        savedState.getStateFlow(EMAIL, ""),
        password,
        savedState.getStateFlow(RESET_EMAIL, ""),
        missing,
    ) { email, password, resetEmail, missing -> Fields(email, password, resetEmail, missing.first, missing.second) }

    private data class Fields(val email: String, val password: String, val resetEmail: String, val emailMissing: Boolean, val passwordMissing: Boolean)

    val state: StateFlow<UiState> =
        combine(fields, loading, resetDialog, messages) { fields, loading, dialog, messages ->
            UiState(
                email = fields.email,
                password = fields.password,
                emailMissing = fields.emailMissing,
                passwordMissing = fields.passwordMissing,
                loading = loading,
                resetDialog = dialog,
                resetEmail = fields.resetEmail,
                messages = messages,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState())

    private val _action = MutableStateFlow<UiAction>(UiAction.None)
    val action: StateFlow<UiAction> = _action.asStateFlow()

    fun onEmailChange(value: String) {
        savedState[EMAIL] = value
        missing.update { it.copy(first = false) }
    }

    fun onPasswordChange(value: String) {
        password.value = value
        missing.update { it.copy(second = false) }
    }

    /** Both fields are required: the server answers an empty login with a 500. */
    fun onLoginClick() {
        if (loading.value) return
        val email = savedState.get<String>(EMAIL).orEmpty().trim()
        val password = password.value
        missing.value = email.isEmpty() to password.isEmpty()
        if (email.isEmpty() || password.isEmpty()) return
        loading.value = true
        viewModelScope.launch {
            val result = authRepository.login(email, password)
            loading.value = false                          // before the outcome, so no state shows both
            when (result) {
                is ApiResult.Success -> _action.value = UiAction.LoggedIn
                is ApiResult.Failure -> addMessage(result.toLoginError())
            }
        }
    }

    fun onRememberPasswordClick() {
        savedState[RESET_EMAIL] = savedState.get<String>(EMAIL).orEmpty()
        resetDialog.value = ResetDialog.AskEmail
    }

    fun onResetEmailChange(value: String) {
        savedState[RESET_EMAIL] = value
    }

    fun onSendReset() {
        val email = savedState.get<String>(RESET_EMAIL).orEmpty().trim()
        if (email.isEmpty() || loading.value) return
        resetDialog.value = null
        loading.value = true
        viewModelScope.launch {
            val result = authRepository.resetPassword(email)
            loading.value = false
            when (result) {
                is ApiResult.Success -> resetDialog.value = ResetDialog.Sent
                is ApiResult.Failure -> result.toUiError()?.let(::addMessage)
            }
        }
    }

    fun onGoToEmail() {
        resetDialog.value = null
        if (!mailAppLauncher.open()) addMessage(UiError.Resource(Res.string.no_app_to_open_link))
    }

    fun onResetDialogDismissed() {
        resetDialog.value = null
    }

    fun onMessageShown(id: Long) = messages.update { list -> list.filterNot { it.id == id } }

    fun onActionDone(handled: UiAction) {
        _action.compareAndSet(handled, UiAction.None)
    }

    private fun addMessage(text: UiError) = messages.update { it + UserMessage(text) }

    /**
     * Design D3: wrong credentials (HTTP 400, `non_field_errors` on the server) → the legacy text; another server
     * message (such as "Usuario no encontrado.") as sent; anything else → generic or no connection.
     */
    private fun ApiResult.Failure.toLoginError(): UiError =
        if (this is ApiResult.Error && code == 400) UiError.Resource(Res.string.access_data_incorrect)
        else toUiError() ?: UiError.Resource(Res.string.access_data_incorrect)
}
