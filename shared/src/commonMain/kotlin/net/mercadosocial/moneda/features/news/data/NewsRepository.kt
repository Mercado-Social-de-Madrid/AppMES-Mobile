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

    /**
     * Fetches and stores one item of the selected node, which [observeNews] then shows (spec `news`, "Item announced
     * by a push and not stored yet"). The next sync keeps it, as the server lists it. Success carries whether it was
     * stored: not when no node is selected or the node changed while it was in flight.
     */
    suspend fun fetchNews(id: String): ApiResult<Boolean> {
        val nodeId = nodesRepository.getSelectedNodeId() ?: return ApiResult.Success(false) // no node: nothing to fetch
        return newsRemoteDS.getNewsItem(nodeId, id)
            .onFailure { Logger.w { "fetchNews($id) failed: $it" } }
            .map { response ->
                // Discarded if the user switched node while it was in flight.
                val stored = nodesRepository.getSelectedNodeId() == nodeId
                if (stored) newsDao.upsert(response.toDbNews())
                stored
            }
    }

    suspend fun deleteAll() = newsDao.deleteAll()
}
