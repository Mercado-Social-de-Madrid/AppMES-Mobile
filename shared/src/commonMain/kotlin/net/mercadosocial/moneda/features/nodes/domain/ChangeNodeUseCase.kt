package net.mercadosocial.moneda.features.nodes.domain

import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.nodes.data.NodesRepository
import net.mercadosocial.moneda.features.sync.domain.RefreshAllDataUseCase

/**
 * Selects a node and syncs its content; clearing the previous node's content happens in the sync. A different node
 * also ends the session (spec `session`, "Logout on node change": an account belongs to one node); reselecting the
 * same node keeps it (the legacy app logged out then too).
 */
class ChangeNodeUseCase(
    private val nodesRepository: NodesRepository,
    private val refreshAllData: RefreshAllDataUseCase,
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(node: Node): List<ApiResult.Failure> {
        if (nodesRepository.getSelectedNodeId() != node.id) authRepository.logout()
        nodesRepository.selectNode(node)
        refreshAllData.clearIfScopeChanged()        // now, not after a sync that may already be running
        return refreshAllData()
    }
}
