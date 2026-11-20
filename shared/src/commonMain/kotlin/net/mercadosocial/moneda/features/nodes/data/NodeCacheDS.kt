package net.mercadosocial.moneda.features.nodes.data

import co.touchlab.kermit.Logger
import com.russhwolf.settings.ExperimentalSettingsApi
import com.russhwolf.settings.ObservableSettings
import com.russhwolf.settings.coroutines.getStringOrNullFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.features.nodes.domain.Node

@OptIn(ExperimentalSettingsApi::class)
class NodeCacheDS(
    private val settings: ObservableSettings,
    private val json: Json,
) {
    companion object {
        const val SELECTED_NODE = "selected_node"
        const val NODES = "nodes"
    }

    private val nodeListSerializer = ListSerializer(Node.serializer())

    val selectedNode: Flow<Node?> =
        settings.getStringOrNullFlow(SELECTED_NODE).map { it?.let(::decode) }

    fun getSelectedNode(): Node? = settings.getStringOrNull(SELECTED_NODE)?.let(::decode)

    fun setSelectedNode(value: Node?) {
        if (value == null) settings.remove(SELECTED_NODE)
        else settings.putString(SELECTED_NODE, json.encodeToString(Node.serializer(), value))
    }

    /** Visible nodes from the last successful sync, empty until then. */
    val nodes: Flow<List<Node>> =
        settings.getStringOrNullFlow(NODES).map { raw -> raw?.let(::decodeNodes).orEmpty() }

    fun setNodes(value: List<Node>) {
        settings.putString(NODES, json.encodeToString(nodeListSerializer, value))
    }

    private fun decodeNodes(raw: String): List<Node>? = try {
        json.decodeFromString(nodeListSerializer, raw)
    } catch (e: SerializationException) {
        Logger.w(e) { "Discarding unreadable $NODES" }
        null
    }

    /** A value written by an older app version that no longer decodes is treated as absent. */
    private fun decode(raw: String): Node? = try {
        json.decodeFromString(Node.serializer(), raw)
    } catch (e: SerializationException) {
        Logger.w(e) { "Discarding unreadable $SELECTED_NODE" }
        null
    }
}
