package net.mercadosocial.moneda.features.membercard.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import net.mercadosocial.moneda.api.ApiEndpoint
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.membercard.data.MemberCardLocalDS
import net.mercadosocial.moneda.features.membercard.domain.MemberCard
import net.mercadosocial.moneda.features.membercard.domain.memberCardFor
import net.mercadosocial.moneda.features.nodes.data.NodesRepository

/**
 * The member card tab (spec `member-card`; legacy `MemberCardPresenter`). Built from the stored account and the
 * selected node only, so it follows a login, the start refresh, a logout and a node change, offline too. Scoped to
 * the home entry, so the intro is shown once per visit at most, and never again after it is dismissed.
 */
class MemberCardViewModel(
    authRepository: AuthRepository,
    nodesRepository: NodesRepository,
    private val apiEndpoint: ApiEndpoint,
    private val localDS: MemberCardLocalDS,
) : ViewModel() {

    sealed interface Content {
        data object Loading : Content
        data object LoggedOut : Content
        data class Card(val card: MemberCard) : Content
    }

    data class UiState(
        val content: Content = Content.Loading,
        /** The one-time intro dialog (design D7). */
        val showIntro: Boolean = false,
    )

    private val showIntro = MutableStateFlow(!localDS.isIntroSeen())

    val state: StateFlow<UiState> =
        combine(authRepository.account, nodesRepository.selectedNode, showIntro) { account, node, intro ->
            UiState(
                content = when {
                    account == null -> Content.LoggedOut
                    node == null -> Content.Loading
                    else -> Content.Card(memberCardFor(account, node, apiEndpoint))
                },
                showIntro = intro,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState())

    /** "Aceptar", or the dialog dismissed: the legacy app marked it seen as soon as it was shown (design D7). */
    fun onIntroDismissed() {
        localDS.setIntroSeen()
        showIntro.value = false
    }
}
