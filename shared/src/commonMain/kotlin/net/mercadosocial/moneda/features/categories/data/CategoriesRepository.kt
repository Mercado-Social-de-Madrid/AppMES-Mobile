package net.mercadosocial.moneda.features.categories.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.map
import net.mercadosocial.moneda.api.onFailure
import net.mercadosocial.moneda.api.onSuccess
import net.mercadosocial.moneda.features.categories.domain.Category
import net.mercadosocial.moneda.features.nodes.data.NodesRepository

class CategoriesRepository(
    private val categoriesDao: CategoriesDao,
    private val categoriesRemoteDS: CategoriesRemoteDS,
    private val nodesRepository: NodesRepository,
) {

    /** Categories of the selected node, in API order. */
    val categories: Flow<List<Category>> =
        categoriesDao.observeCategories().map { list -> list.map { it.toDomainCategory() } }

    suspend fun getCategories(): List<Category> = categories.first()

    suspend fun syncCategories(): ApiResult<Unit> {
        val nodeId = nodesRepository.getSelectedNodeId() ?: return ApiResult.Success(Unit) // no node yet
        return categoriesRemoteDS.getCategories(nodeId)
            .onSuccess { response ->
                // Discard the response if the user switched node while it was in flight.
                if (nodesRepository.getSelectedNodeId() == nodeId) {
                    categoriesDao.replaceAll(response.mapIndexed { index, item -> item.toDbCategory(position = index) })
                }
            }
            .onFailure { Logger.e { "syncCategories failed: $it" } }
            .map { }
    }

    suspend fun deleteAll() = categoriesDao.deleteAll()
}
