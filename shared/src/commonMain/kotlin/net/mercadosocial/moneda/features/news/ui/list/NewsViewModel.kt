package net.mercadosocial.moneda.features.news.ui.list

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import net.mercadosocial.moneda.features.news.data.NewsRepository
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.sync.domain.RefreshAllDataUseCase
import net.mercadosocial.moneda.features.sync.domain.SyncedContent
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.toUiError

/**
 * Stored news of the selected node. Loading and error are shown only while nothing is stored; stored news
 * is always shown, whatever the last sync did (spec `news`, "News list states").
 */
class NewsViewModel(
    newsRepository: NewsRepository,
    private val refreshAllData: RefreshAllDataUseCase,
    nodesRepository: NodesRepository,
) : ViewModel() {

    val state: StateFlow<UiState> =
        combine(
            newsRepository.news,
            refreshAllData.syncStateFlow,
            nodesRepository.selectedNode
        ) { news, sync, node ->
            val nothingStored = news.isEmpty()
            UiState(
                loading = nothingStored && sync.syncing,
                news = news,
                error = if (nothingStored && !sync.syncing) sync.failures[SyncedContent.News]?.toUiError() else null,
                nodeName = node?.name.orEmpty(),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UiState(loading = true))

    data class UiState(
        val loading: Boolean = false,
        val news: List<News> = emptyList(),
        val error: UiError? = null,
        val nodeName: String = "",
    ) {
        val isEmpty: Boolean get() = !loading && error == null && news.isEmpty()
    }

    fun onRetry() {
        viewModelScope.launch { refreshAllData() }
    }
}
