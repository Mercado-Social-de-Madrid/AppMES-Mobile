package net.mercadosocial.moneda.features.nodes.domain

import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.sync.domain.RefreshAllDataUseCase

/** Selects a node and syncs its content; clearing the previous node's content happens in the sync. */
class ChangeNodeUseCase(
    private val nodesRepository: NodesRepository,
    private val refreshAllData: RefreshAllDataUseCase,
) {
    suspend operator fun invoke(node: Node): List<ApiResult.Failure> {
        nodesRepository.selectNode(node)
        refreshAllData.clearIfScopeChanged()        // now, not after a sync that may already be running
        return refreshAllData()
    }
}
