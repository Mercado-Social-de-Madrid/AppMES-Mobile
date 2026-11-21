package net.mercadosocial.moneda.features.news.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.invalid_link
import mes_mobile_app.shared.generated.resources.no_app_to_open_link
import net.mercadosocial.moneda.features.news.data.NewsRepository
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.UserMessage

class NewsDetailViewModel(
    private val id: String,
    newsRepository: NewsRepository,
) : ViewModel() {

    private val messages = MutableStateFlow<List<UserMessage>>(emptyList())

    val state: StateFlow<UiState> =
        combine(newsRepository.observeNews(id), messages) { news, messages ->
            UiState(loading = false, news = news, messages = messages)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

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
