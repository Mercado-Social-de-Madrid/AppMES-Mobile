package net.mercadosocial.moneda.features.nodes.data

import co.touchlab.kermit.Logger
import kotlinx.coroutines.flow.Flow
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.map
import net.mercadosocial.moneda.api.onFailure
import net.mercadosocial.moneda.api.onSuccess
import net.mercadosocial.moneda.features.nodes.domain.Node

class NodesRepository(
    private val nodesRemoteDS: NodesRemoteDS,
    private val nodeCacheDS: NodeCacheDS,
) {

    /** Visible nodes, in the order the API returns them. */
    val nodes: Flow<List<Node>> = nodeCacheDS.nodes

    val selectedNode: Flow<Node?> = nodeCacheDS.selectedNode

    fun getSelectedNode(): Node? = nodeCacheDS.getSelectedNode()

    fun getSelectedNodeId(): Long? = nodeCacheDS.getSelectedNode()?.id

    fun selectNode(node: Node) = nodeCacheDS.setSelectedNode(node)

    suspend fun syncNodes(): ApiResult<Unit> =
        nodesRemoteDS.getNodes()
            .onSuccess { response ->
                val nodes = response.filter { it.visible }.map { it.toDomainNode() }
                nodeCacheDS.setNodes(nodes)
                // Keep the selected node's data (name, enabled languages) up to date, as the legacy app did.
                val selected = nodeCacheDS.getSelectedNode()
                nodes.firstOrNull { it.id == selected?.id }?.takeIf { it != selected }?.let(nodeCacheDS::setSelectedNode)
            }
            .onFailure { Logger.e { "syncNodes failed: $it" } }
            .map { }
}
