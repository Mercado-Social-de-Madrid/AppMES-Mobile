package net.mercadosocial.moneda.features.sync.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.categories.data.CategoriesRepository
import net.mercadosocial.moneda.features.entities.data.ProvidersRepository
import net.mercadosocial.moneda.features.news.data.NewsRepository
import net.mercadosocial.moneda.features.nodes.data.ContentLanguageProvider
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.offers.data.OffersRepository
import net.mercadosocial.moneda.features.push.domain.PushTopicsSync
import net.mercadosocial.moneda.features.sync.data.SyncCacheDS

class RefreshAllDataUseCase(
    private val nodesRepository: NodesRepository,
    private val newsRepository: NewsRepository,
    private val categoriesRepository: CategoriesRepository,
    private val providersRepository: ProvidersRepository,
    private val offersRepository: OffersRepository,
    private val syncCacheDS: SyncCacheDS,
    private val contentLanguage: ContentLanguageProvider,
    private val pushTopicsSync: PushTopicsSync,
) {

    private val mutex = Mutex()

    private val _syncStateFlow = MutableStateFlow(SyncDataState())
    val syncStateFlow: StateFlow<SyncDataState> = _syncStateFlow.asStateFlow()

    data class SyncDataState(
        val syncing: Boolean = false,
        /** Failures of the last finished sync, per synced content: a screen only shows its own content's failure. */
        val failures: Map<SyncedContent, ApiResult.Failure> = emptyMap(),
    )

    /** Runs one sync at a time; a call made while a sync is running waits for it and then runs again. */
    suspend operator fun invoke(): List<ApiResult.Failure> = mutex.withLock {
        _syncStateFlow.update { it.copy(syncing = true) }
        try {
            clearIfScopeChanged()                          // before any request: a node change hides old content at once
            val results = buildMap {
                put(SyncedContent.Nodes, nodesRepository.syncNodes())   // refreshes the node's enabled languages…
                clearIfScopeChanged()                                   // …which can change the content language
                pushTopicsSync.request()          // the node and language are final now; never waited for (U17, D2)
                put(SyncedContent.News, newsRepository.syncNews())
                put(SyncedContent.Categories, categoriesRepository.syncCategories())  // before the entities that refer to them
                put(SyncedContent.Providers, providersRepository.syncProviders())
                put(SyncedContent.Offers, offersRepository.syncOffers())
            }
            val failures = results.filterValues { it is ApiResult.Failure }.mapValues { it.value as ApiResult.Failure }

            _syncStateFlow.update { SyncDataState(syncing = false, failures = failures) }
            failures.values.toList()
        } finally {
            _syncStateFlow.update { it.copy(syncing = false) }  // also on cancellation
        }
    }

    /**
     * Room holds content for one (node, language) only — doc 02, "Content scope".
     *
     * Also called without the lock by `ChangeNodeUseCase`, so a node change hides the previous node's
     * content at once even while another sync runs. That is safe: a sync never writes the content of a node
     * that is no longer selected, and the next successful sync replaces anything written in between.
     */
    suspend fun clearIfScopeChanged() {
        val current = ContentScope(nodesRepository.getSelectedNodeId(), contentLanguage.current())
        if (syncCacheDS.getLastScope() != current) {
            newsRepository.deleteAll()
            categoriesRepository.deleteAll()
            providersRepository.deleteAll()
            offersRepository.deleteAll()
            syncCacheDS.setLastScope(current)
        }
    }
}
