package net.mercadosocial.moneda.features.entities.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import net.mercadosocial.moneda.api.ApiEndpoint
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.map
import net.mercadosocial.moneda.api.onFailure
import net.mercadosocial.moneda.api.onSuccess
import net.mercadosocial.moneda.features.categories.data.CategoriesRepository
import net.mercadosocial.moneda.features.entities.domain.Provider
import net.mercadosocial.moneda.features.entities.domain.ProviderDetail
import net.mercadosocial.moneda.features.nodes.data.NodesRepository

class ProvidersRepository(
    private val providersDao: ProvidersDao,
    private val providersRemoteDS: ProvidersRemoteDS,
    private val categoriesRepository: CategoriesRepository,
    private val nodesRepository: NodesRepository,
    private val apiEndpoint: ApiEndpoint,
) {

    /** Stored active entities of the selected node, with their categories; in no particular order. */
    val providers: Flow<List<Provider>> =
        combine(providersDao.observeProviders(), categoriesRepository.categories) { providers, categories ->
            providers.map { it.toDomainProvider(categories = categories, mediaUrl = apiEndpoint.mediaUrl) }
        }

    /** One stored entity's detail, updated by every sync; null when it is not stored (spec `entity-detail`). */
    fun observeProviderDetail(id: String): Flow<ProviderDetail?> =
        combine(providersDao.observeProvider(id), categoriesRepository.categories) { row, categories ->
            row?.toDomainProviderDetail(categories = categories, mediaUrl = apiEndpoint.mediaUrl)
        }

    suspend fun syncProviders(): ApiResult<Unit> {
        val nodeId = nodesRepository.getSelectedNodeId() ?: return ApiResult.Success(Unit) // no node yet
        return providersRemoteDS.getProviders(nodeId)
            .onSuccess { response ->
                // Discard the response if the user switched node while it was in flight.
                if (nodesRepository.getSelectedNodeId() == nodeId) {
                    providersDao.replaceAll(response.toDbProviders())
                }
            }
            .onFailure { Logger.e { "syncProviders failed: $it" } }
            .map { }
    }

    /**
     * Server-side search: the node's active entities matching [text] and any of [categoryIds], in the
     * server's order. The result is not stored. Blank text and an empty set mean no criterion.
     */
    suspend fun search(text: String?, categoryIds: Set<String>): ApiResult<List<Provider>> {
        val nodeId = nodesRepository.getSelectedNodeId() ?: return ApiResult.Success(emptyList())
        return providersRemoteDS.getProviders(nodeId, search = text, categoryIds = categoryIds)
            .onFailure { Logger.e { "search providers failed: $it" } }
            .map { response ->
                val categories = categoriesRepository.getCategories()
                response.filter { it.isListed }.map { it.toDomainProvider(categories = categories, mediaUrl = apiEndpoint.mediaUrl) }
            }
    }

    suspend fun deleteAll() = providersDao.deleteAll()
}
