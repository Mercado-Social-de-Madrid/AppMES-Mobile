package net.mercadosocial.moneda.features.highlighted.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import net.mercadosocial.moneda.features.highlighted.domain.HighlightedItem
import net.mercadosocial.moneda.features.highlighted.domain.mergeHighlighted
import net.mercadosocial.moneda.features.news.data.NewsRepository
import net.mercadosocial.moneda.features.offers.data.OffersRepository
import net.mercadosocial.moneda.features.sync.domain.RefreshAllDataUseCase
import net.mercadosocial.moneda.features.sync.domain.SyncedContent
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.toUiError
import kotlin.time.Clock

/**
 * The "Highlighted" list (spec `highlighted`): stored news and current offers, newest first. Loading and error
 * are shown only while nothing is listed; listed items are always shown, whatever the last sync did.
 */
class HighlightedViewModel(
    newsRepository: NewsRepository,
    offersRepository: OffersRepository,
    private val refreshAllData: RefreshAllDataUseCase,
    private val clock: Clock,
) : ViewModel() {

    val state: StateFlow<UiState> =
        combine(newsRepository.news, offersRepository.offers, refreshAllData.syncStateFlow) { news, offers, sync ->
            val items = mergeHighlighted(news, offers, today = clock.todayIn(TimeZone.currentSystemDefault()))
            val nothingListed = items.isEmpty()
            val failure = sync.failures[SyncedContent.News] ?: sync.failures[SyncedContent.Offers]
            UiState(
                loading = nothingListed && sync.syncing,
                items = items,
                error = if (nothingListed && !sync.syncing) failure?.toUiError() else null,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    data class UiState(
        val loading: Boolean = false,
        val items: List<HighlightedItem> = emptyList(),
        val error: UiError? = null,
    ) {
        val isEmpty: Boolean get() = !loading && error == null && items.isEmpty()
    }

    fun onRetry() {
        viewModelScope.launch { refreshAllData() }
    }
}
