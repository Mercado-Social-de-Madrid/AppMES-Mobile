package net.mercadosocial.moneda.features.news.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import net.mercadosocial.moneda.api.ApiResult
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.invalid_link
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import net.mercadosocial.moneda.features.news.data.NewsRepository
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.UserMessage

class NewsDetailViewModel(
    private val id: String,
    private val newsRepository: NewsRepository,
) : ViewModel() {

    private val messages = MutableStateFlow<List<UserMessage>>(emptyList())

    private enum class Fetch { NotStarted, Running, Done }

    /** Where the fetch of an item that was not stored when the detail opened is (design D7, U17). */
    private val fetch = MutableStateFlow(Fetch.NotStarted)

    val state: StateFlow<UiState> =
        combine(newsRepository.observeNews(id).onEach(::fetchIfMissing), fetch, messages) { news, fetch, messages ->
            UiState(loading = news == null && fetch != Fetch.Done, news = news, messages = messages)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    /**
     * Only the first stored value decides: an item missing when the detail opens (a push can announce one before the
     * next sync) is fetched once, while loading; one removed later by a sync is not fetched again.
     */
    private fun fetchIfMissing(news: News?) {
        if (fetch.value == Fetch.Done) return
        if (news != null) {
            // Stored at open, or the fetched row reaching the query: the fetch ends in the same emission that shows
            // it, so a sync removing it right after shows "not found", never "loading" again.
            fetch.value = Fetch.Done
            return
        }
        if (fetch.value == Fetch.Running) return
        fetch.value = Fetch.Running
        viewModelScope.launch {
            // A 404 or a failure leaves it missing. A stored row reaches the query a moment after the write, so
            // loading ends when it shows (above): ending it at once would flash the "not found" view for a frame.
            val stored = newsRepository.fetchNews(id)
            if (stored !is ApiResult.Success || !stored.data) fetch.value = Fetch.Done
        }
    }

    private val _action = MutableStateFlow<UiAction>(UiAction.None)
    val action: StateFlow<UiAction> = _action.asStateFlow()

    data class UiState(
        val loading: Boolean = false,
        val news: News? = null,
        val messages: List<UserMessage> = emptyList(),
    ) {
        val notFound: Boolean get() = !loading && news == null
    }

    sealed interface UiAction {
        data object None : UiAction
        data class OpenLink(val url: String) : UiAction
    }

    fun onMoreInfoClick() {
        val news = state.value.news ?: return
        val url = news.moreInfoWebUrl
        if (url != null) _action.value = UiAction.OpenLink(url)
        else messages.update { it + UserMessage(UiError.Resource(Res.string.invalid_link)) }
    }

    /** The screen could not open the more-info link (no app handles it). */
    fun onLinkNotOpened() = messages.update { it + UserMessage(UiError.Resource(Res.string.no_app_to_open_link)) }

    fun onMessageShown(id: Long) = messages.update { list -> list.filterNot { it.id == id } }

    fun onActionDone(handled: UiAction) {
        _action.compareAndSet(handled, UiAction.None)
    }
}
