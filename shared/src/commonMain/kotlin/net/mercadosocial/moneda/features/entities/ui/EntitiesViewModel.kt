package net.mercadosocial.moneda.features.entities.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.categories.data.CategoriesRepository
import net.mercadosocial.moneda.features.categories.domain.Category
import net.mercadosocial.moneda.features.entities.data.ProvidersRepository
import net.mercadosocial.moneda.features.entities.domain.EntitiesFilter
import net.mercadosocial.moneda.features.entities.domain.MapStyle
import net.mercadosocial.moneda.features.entities.domain.Provider
import net.mercadosocial.moneda.features.entities.domain.applyLocalFilters
import net.mercadosocial.moneda.features.entities.domain.inSessionOrder
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.sync.domain.RefreshAllDataUseCase
import net.mercadosocial.moneda.features.sync.domain.SyncedContent
import net.mercadosocial.moneda.shared.ui.UiError
import net.mercadosocial.moneda.shared.ui.toUiError
import kotlin.random.Random

/**
 * The "Entities" tab (spec `entities-list`). Without a server-side criterion it shows the stored entities in
 * the session's order, filtered on the device; with text or categories it shows a server search, in the
 * server's order. The applied filter and the order's seed are kept in [SavedStateHandle].
 *
 * The home entry, and with it this ViewModel, outlives a node change, so the filter and the seed are reset
 * here when the node id changes (doc 04, "Home screen"). The list/map view (spec `entities-map`) is kept: it is also
 * in [SavedStateHandle], so it survives tab switches and opening an entity, and a new session starts on the list.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EntitiesViewModel(
    private val providersRepository: ProvidersRepository,
    private val categoriesRepository: CategoriesRepository,
    nodesRepository: NodesRepository,
    private val refreshAllData: RefreshAllDataUseCase,
    private val mapStyle: MapStyle,
    private val savedState: SavedStateHandle,
) : ViewModel() {

    companion object {
        private const val SEED = "seed"
        private const val FILTER = "filter"
        private const val VIEW = "view"
    }

    /** What the tab shows: the list or the map of the same entities (legacy `SCREEN_ENTITIES_TYPE_LIST` / `_MAP`). */
    enum class EntitiesView { List, Map }

    data class UiState(
        val loading: Boolean = false,
        val entities: List<Provider> = emptyList(),
        val error: UiError? = null,
        /** The applied filter; the panel opens with it. */
        val filter: EntitiesFilter = EntitiesFilter(),
        /** The node's categories, for the panel. */
        val categories: List<Category> = emptyList(),
        val view: EntitiesView = EntitiesView.List,
        /** The instance's map style (`InstanceConfig.MAP_STYLE_URL`, design D2). */
        val mapStyleUrl: String = "",
    ) {
        val isEmpty: Boolean get() = !loading && error == null && entities.isEmpty()
    }

    /** What the list shows for one applied filter; carrying the filter keeps the two consistent in [UiState]. */
    private data class ListResult(
        val filter: EntitiesFilter,
        val loading: Boolean = false,
        val entities: List<Provider> = emptyList(),
        val error: UiError? = null,
    )

    /** A server request; the attempt changes on retry. */
    private data class SearchKey(val filter: EntitiesFilter, val attempt: Int)

    /** Drawn when the ViewModel is first created: a new app session draws a new order. */
    private val seed = savedState.getStateFlow(SEED, Random.nextLong())
    private val filter: Flow<EntitiesFilter> = savedState.getStateFlow(FILTER, "").map(::decode)
    private val searchAttempt = MutableStateFlow(0)
    private val view: Flow<EntitiesView> = savedState.getStateFlow(VIEW, EntitiesView.List.name).map(::decodeView)

    /**
     * The last search result, so collecting the state again (back from a detail) does not repeat the request.
     * Applying or removing a filter clears it.
     */
    private var lastSearch: Pair<SearchKey, ListResult>? = null

    private val results: Flow<ListResult> =
        combine(filter, searchAttempt) { filter, attempt -> SearchKey(filter, attempt) }
            .flatMapLatest { key -> if (key.filter.isServerSide) searchResults(key) else storedResults(key.filter) }

    val state: StateFlow<UiState> =
        combine(results, categoriesRepository.categories, view) { result, categories, view ->
            UiState(
                loading = result.loading,
                entities = result.entities,
                error = result.error,
                filter = result.filter,
                categories = categories,
                view = view,
                mapStyleUrl = mapStyle.url,
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            // The restored filter and view from the start, so the screen never sees a change that did not happen.
            UiState(
                loading = true,
                filter = decode(savedState[FILTER] ?: ""),
                view = decodeView(savedState[VIEW] ?: ""),
                mapStyleUrl = mapStyle.url,
            ),
        )

    init {
        viewModelScope.launch {
            var lastNodeId: Long? = null
            nodesRepository.selectedNode.collect { node ->
                if (lastNodeId != null && node?.id != lastNodeId) {
                    savedState[FILTER] = ""
                    savedState[SEED] = Random.nextLong()
                    lastSearch = null
                }
                lastNodeId = node?.id
            }
        }
    }

    /** Loading and error only while nothing is stored, as for the news (spec "Entities list states"). */
    private fun storedResults(filter: EntitiesFilter): Flow<ListResult> =
        combine(providersRepository.providers, seed, refreshAllData.syncStateFlow) { providers, seed, sync ->
            val nothingStored = providers.isEmpty()
            ListResult(
                filter = filter,
                loading = nothingStored && sync.syncing,
                entities = providers.inSessionOrder(seed).applyLocalFilters(filter),
                error = if (nothingStored && !sync.syncing) sync.failures[SyncedContent.Providers]?.toUiError() else null,
            )
        }

    private fun searchResults(key: SearchKey): Flow<ListResult> = flow {
        lastSearch?.takeIf { it.first == key }?.let { (_, cached) ->
            emit(cached)
            return@flow
        }
        emit(ListResult(filter = key.filter, loading = true))
        val result = when (val response = providersRepository.search(key.filter.searchText, key.filter.categoryIds)) {
            is ApiResult.Success -> ListResult(filter = key.filter, entities = response.data.applyLocalFilters(key.filter))
            is ApiResult.Failure -> ListResult(filter = key.filter, error = response.toUiError())
        }
        lastSearch = key to result
        emit(result)
    }

    fun onApplyFilter(filter: EntitiesFilter) {
        viewModelScope.launch {
            val allIds = categoriesRepository.getCategories().map { it.id }.toSet()
            val applied = filter.normalized(allIds)
            lastSearch = null
            savedState[FILTER] = if (applied.isActive) Json.encodeToString(EntitiesFilter.serializer(), applied) else ""
        }
    }

    fun onRemoveFilter() {
        lastSearch = null
        savedState[FILTER] = ""
    }

    /** The toolbar's map/list action (legacy `onMapListButtonClick`). */
    fun onToggleView() {
        val current = decodeView(savedState[VIEW] ?: "")
        savedState[VIEW] = (if (current == EntitiesView.List) EntitiesView.Map else EntitiesView.List).name
    }

    /** Repeats the failed search, or the sync when the stored list failed to load. */
    fun onRetry() {
        if (decode(savedState[FILTER] ?: "").isServerSide) {
            searchAttempt.update { it + 1 }
        } else {
            viewModelScope.launch { refreshAllData() }
        }
    }

    private fun decodeView(raw: String): EntitiesView = EntitiesView.entries.firstOrNull { it.name == raw } ?: EntitiesView.List

    /** A value written by an older app version that no longer decodes is treated as no filter. */
    private fun decode(raw: String): EntitiesFilter =
        if (raw.isEmpty()) EntitiesFilter()
        else try {
            Json.decodeFromString(EntitiesFilter.serializer(), raw)
        } catch (e: SerializationException) {
            Logger.w(e) { "Discarding unreadable saved entities filter" }
            EntitiesFilter()
        } catch (e: IllegalArgumentException) {
            Logger.w(e) { "Discarding unreadable saved entities filter" }
            EntitiesFilter()
        }
}
