package net.mercadosocial.moneda.features.news.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import net.mercadosocial.moneda.api.ApiEndpoint
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.map
import net.mercadosocial.moneda.api.onFailure
import net.mercadosocial.moneda.api.onSuccess
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.features.nodes.data.NodesRepository

class NewsRepository(
    private val newsDao: NewsDao,
    private val newsRemoteDS: NewsRemoteDS,
    private val nodesRepository: NodesRepository,
    private val apiEndpoint: ApiEndpoint,
) {

    /** News of the selected node, newest first. */
    val news: Flow<List<News>> =
        newsDao.observeNews().map { list -> list.map { it.toDomainNews(apiEndpoint.mediaUrl) } }

    fun observeNews(id: String): Flow<News?> =
        newsDao.observeNewsById(id).map { it?.toDomainNews(apiEndpoint.mediaUrl) }

    suspend fun syncNews(): ApiResult<Unit> {
        val nodeId = nodesRepository.getSelectedNodeId() ?: return ApiResult.Success(Unit) // no node yet
        return newsRemoteDS.getNews(nodeId)
            .onSuccess { response ->
                // Discard the response if the user switched node while it was in flight.
                if (nodesRepository.getSelectedNodeId() == nodeId) {
                    newsDao.replaceAll(response.map { it.toDbNews() })
                }
            }
            .onFailure { Logger.e { "syncNews failed: $it" } }
            .map { }
    }

    suspend fun deleteAll() = newsDao.deleteAll()
}
