package net.mercadosocial.moneda.features.offers.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.mercadosocial.moneda.api.ApiResult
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
    private val offersRepository: OffersRepository,
) : ViewModel() {

    data class UiState(
        val loading: Boolean = false,
        val offer: Offer? = null,
        val messages: List<UserMessage> = emptyList(),
    ) {
        /** Not stored: removed by a sync, or missing when opened and not fetched (a 404, or the request failed). */
        val notAvailable: Boolean get() = !loading && offer == null
    }

    private val messages = MutableStateFlow<List<UserMessage>>(emptyList())

    private enum class Fetch { NotStarted, Running, Done }

    /** Where the fetch of an item that was not stored when the detail opened is (design D7, U17). */
    private val fetch = MutableStateFlow(Fetch.NotStarted)

    val state: StateFlow<UiState> =
        combine(offersRepository.observeOffer(id).onEach(::fetchIfMissing), fetch, messages) { offer, fetch, messages ->
            UiState(loading = offer == null && fetch != Fetch.Done, offer = offer, messages = messages)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    /**
     * Only the first stored value decides: an item missing when the detail opens (a push can announce one before the
     * next sync) is fetched once, while loading; one removed later by a sync is not fetched again.
     */
    private fun fetchIfMissing(offer: Offer?) {
        if (fetch.value == Fetch.Done) return
        if (offer != null) {
            // Stored at open, or the fetched row reaching the query: the fetch ends in the same emission that shows
            // it, so a sync removing it right after shows "not available", never "loading" again.
            fetch.value = Fetch.Done
            return
        }
        if (fetch.value == Fetch.Running) return
        fetch.value = Fetch.Running
        viewModelScope.launch {
            // A 404 or a failure leaves it missing. A stored row reaches the query a moment after the write, so
            // loading ends when it shows (above): ending it at once would flash the "not available" view for a frame.
            val stored = offersRepository.fetchOffer(id)
            if (stored !is ApiResult.Success || !stored.data) fetch.value = Fetch.Done
        }
    }

    /** The screen could not open a link of the description (no app handles it). */
    fun onLinkNotOpened() = messages.update { it + UserMessage(UiError.Resource(Res.string.no_app_to_open_link)) }

    fun onMessageShown(id: Long) = messages.update { list -> list.filterNot { it.id == id } }
}
