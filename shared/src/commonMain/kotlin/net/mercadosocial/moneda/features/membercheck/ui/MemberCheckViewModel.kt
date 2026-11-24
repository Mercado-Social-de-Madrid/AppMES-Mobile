package net.mercadosocial.moneda.features.membercheck.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.error_no_connection
import mes_mobile_app.shared.generated.resources.error_unexpected
import mes_mobile_app.shared.generated.resources.member_id_not_found
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.auth.domain.AccountType
import net.mercadosocial.moneda.features.membercheck.data.MemberCheckRepository
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.toUiError

/**
 * The member check dialog (spec `member-check`; legacy `MemberCheckHelper.checkMemberStatus` and
 * `MainPresenter.checkIntentUriReceived`). One check per dialog, started once in `init` (design D2): a scan, a typed
 * id or a link opens the dialog with [city] and [memberId].
 */
class MemberCheckViewModel(
    /** Blank when the link had none ("not valid"). */
    private val city: String,
    private val memberId: String,
    private val authRepository: AuthRepository,
    private val repository: MemberCheckRepository,
) : ViewModel() {

    sealed interface UiState {
        /** Not logged in as an entity: only entities check members. */
        data object NotAllowed : UiState
        /** A member card link without its node or member id. */
        data object InvalidLink : UiState
        data class Checking(val memberId: String) : UiState
        data class Result(val memberId: String, val isActive: Boolean) : UiState
        data class Failed(val error: UiError) : UiState
    }

    private val _state = MutableStateFlow<UiState>(UiState.Checking(memberId.trim()))
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        val cityValue = city.trim()
        val memberIdValue = memberId.trim()
        when {
            authRepository.currentAccount()?.type != AccountType.Entity ->
                _state.value = UiState.NotAllowed
            cityValue.isEmpty() || memberIdValue.isEmpty() -> _state.value = UiState.InvalidLink
            else -> viewModelScope.launch {
                _state.value = UiState.Checking(memberIdValue)
                _state.value = when (val result = repository.check(cityValue, memberIdValue)) {
                    is ApiResult.Success -> UiState.Result(memberId = result.data.memberId, isActive = result.data.isActive)
                    is ApiResult.Error ->
                        if (result.code == 404) UiState.Failed(UiError.Resource(Res.string.member_id_not_found))
                        else UiState.Failed(result.toUiError() ?: UiError.Resource(Res.string.error_unexpected))
                    is ApiResult.NetworkError -> UiState.Failed(UiError.Resource(Res.string.error_no_connection))
                    is ApiResult.UnexpectedError -> UiState.Failed(UiError.Resource(Res.string.error_unexpected))
                }
            }
        }
    }
}
