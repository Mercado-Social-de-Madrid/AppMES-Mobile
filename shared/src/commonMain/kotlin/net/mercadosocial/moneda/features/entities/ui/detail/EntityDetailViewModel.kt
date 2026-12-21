package net.mercadosocial.moneda.features.entities.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.invalid_link
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.entities.data.ProvidersRepository
import net.mercadosocial.moneda.features.entities.domain.BenefitLink
import net.mercadosocial.moneda.features.entities.domain.ProviderDetail
import net.mercadosocial.moneda.features.entities.domain.classifyBenefitLink
import net.mercadosocial.moneda.features.entities.domain.currentOffers
import net.mercadosocial.moneda.features.entities.domain.forVisitor
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.UserMessage
import net.mercadosocial.moneda.util.MapLauncher
import net.mercadosocial.moneda.util.openStreetMapUrl
import kotlin.time.Clock

/**
 * The entity detail (spec `entity-detail`), read from the stored entity so it works offline. Links that need a
 * decision (the map, benefit links) go through here; plain contact links open straight from the screen.
 */
class EntityDetailViewModel(
    private val id: String,
    providersRepository: ProvidersRepository,
    nodesRepository: NodesRepository,
    private val mapLauncher: MapLauncher,
    private val clock: Clock,
    authRepository: AuthRepository,
) : ViewModel() {

    /**
     * The logged-in account, for the member number in the benefit mail's subject and the benefit's member-only
     * parts, hidden without a session (spec `entity-detail`).
     */
    private val account = authRepository.account.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    data class UiState(
        val loading: Boolean = false,
        /** Its offers are already the current ones ([currentOffers]); without a session, its benefit is [forVisitor]. */
        val detail: ProviderDetail? = null,
        /** The selected node's badge image; null → the app's default badge. */
        val balanceBadgeUrl: String? = null,
        val messages: List<UserMessage> = emptyList(),
    ) {
        /** Not stored: removed by a sync, or never stored. */
        val notAvailable: Boolean get() = !loading && detail == null
    }

    sealed interface UiAction {
        data object None : UiAction
        data class OpenLink(val url: String) : UiAction
        /** The screen builds the mail, because its subject is a localized string. */
        data class OpenBenefitMail(val address: String, val memberId: String? = null) : UiAction
    }

    private val messages = MutableStateFlow<List<UserMessage>>(emptyList())

    val state: StateFlow<UiState> =
        combine(providersRepository.observeProviderDetail(id), nodesRepository.selectedNode, account, messages) { detail, node, account, messages ->
            UiState(
                loading = false,
                detail = detail?.let {
                    it.copy(
                        offers = currentOffers(it.offers, today = clock.todayIn(TimeZone.currentSystemDefault())),
                        benefit = if (account == null) it.benefit.forVisitor() else it.benefit,
                    )
                },
                balanceBadgeUrl = node?.balanceBadgeUrl,
                messages = messages,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    private val _action = MutableStateFlow<UiAction>(UiAction.None)
    val action: StateFlow<UiAction> = _action.asStateFlow()

    /** A maps app of the user's choice, or OpenStreetMap in the in-app browser when none is installed. */
    fun onMapClick() {
        val detail = state.value.detail ?: return
        val location = detail.location ?: return
        if (!mapLauncher.open(location.latitude, location.longitude, detail.name)) {
            _action.value = UiAction.OpenLink(openStreetMapUrl(location.latitude, location.longitude))
        }
    }

    fun onBenefitLinkClick(link: String) {
        when (val target = classifyBenefitLink(link)) {
            is BenefitLink.Web -> _action.value = UiAction.OpenLink(target.url)
            is BenefitLink.Email -> _action.value = UiAction.OpenBenefitMail(target.address, memberId = account.value?.memberId)
            BenefitLink.Invalid -> addMessage(UiError.Resource(Res.string.invalid_link))
        }
    }

    /** The screen could not open a link (no app handles it). */
    fun onLinkNotOpened() = addMessage(UiError.Resource(Res.string.no_app_to_open_link))

    fun onMessageShown(id: Long) = messages.update { list -> list.filterNot { it.id == id } }

    fun onActionDone(handled: UiAction) {
        _action.compareAndSet(handled, UiAction.None)
    }

    private fun addMessage(text: UiError) = messages.update { it + UserMessage(text) }
}
