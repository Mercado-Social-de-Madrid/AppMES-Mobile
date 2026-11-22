package net.mercadosocial.moneda.features.offers.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import net.mercadosocial.moneda.api.ApiEndpoint
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.map
import net.mercadosocial.moneda.api.onFailure
import net.mercadosocial.moneda.api.onSuccess
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.offers.domain.Offer

/** The selected node's offers, all of them: screens keep the current ones ([Offer.isCurrent], design D1). */
class OffersRepository(
    private val offersDao: OffersDao,
    private val offersRemoteDS: OffersRemoteDS,
    private val nodesRepository: NodesRepository,
    private val apiEndpoint: ApiEndpoint,
) {

    /** Newest first by published date; offers without one come last. */
    val offers: Flow<List<Offer>> =
        offersDao.observeOffers().map { list -> list.map { it.toDomainOffer(apiEndpoint.mediaUrl) } }

    fun observeOffer(id: String): Flow<Offer?> =
        offersDao.observeOffer(id).map { it?.toDomainOffer(apiEndpoint.mediaUrl) }

    suspend fun syncOffers(): ApiResult<Unit> {
        val nodeId = nodesRepository.getSelectedNodeId() ?: return ApiResult.Success(Unit) // no node yet
        return offersRemoteDS.getOffers(nodeId)
            .onSuccess { response ->
                // Discard the response if the user switched node while it was in flight.
                if (nodesRepository.getSelectedNodeId() == nodeId) {
                    offersDao.replaceAll(response.map { it.toDbOffer() })
                }
            }
            .onFailure { Logger.e { "syncOffers failed: $it" } }
            .map { }
    }

    suspend fun deleteAll() = offersDao.deleteAll()
}
