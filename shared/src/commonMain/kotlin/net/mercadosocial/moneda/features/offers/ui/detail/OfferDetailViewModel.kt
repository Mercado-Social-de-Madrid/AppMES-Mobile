package net.mercadosocial.moneda.features.offers.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import net.mercadosocial.moneda.features.offers.data.OffersRepository
import net.mercadosocial.moneda.features.offers.domain.Offer
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.UserMessage

/**
 * The offer detail (spec `offers`), read from the stored offer so it works offline and follows syncs. It opens
 * any stored offer, current or not: lists only show current ones, but a notification (U17) may point at any.
 */
class OfferDetailViewModel(
    private val id: String,
    offersRepository: OffersRepository,
) : ViewModel() {

    data class UiState(
        val loading: Boolean = false,
        val offer: Offer? = null,
        val messages: List<UserMessage> = emptyList(),
    ) {
        /** Not stored: removed by a sync, or the offers sync has not stored it (yet). */
        val notAvailable: Boolean get() = !loading && offer == null
    }

    private val messages = MutableStateFlow<List<UserMessage>>(emptyList())

    val state: StateFlow<UiState> =
        combine(offersRepository.observeOffer(id), messages) { offer, messages ->
            UiState(loading = false, offer = offer, messages = messages)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    /** The screen could not open a link of the description (no app handles it). */
    fun onLinkNotOpened() = messages.update { it + UserMessage(UiError.Resource(Res.string.no_app_to_open_link)) }

    fun onMessageShown(id: Long) = messages.update { list -> list.filterNot { it.id == id } }
}
