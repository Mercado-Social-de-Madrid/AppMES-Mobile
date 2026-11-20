package net.mercadosocial.moneda.migration

import co.touchlab.kermit.Logger
import com.russhwolf.settings.Settings
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.features.nodes.data.NodeCacheDS
import net.mercadosocial.moneda.features.nodes.data.NodeResponse
import net.mercadosocial.moneda.features.nodes.data.toDomainNode

/**
 * Migrates data the legacy Java app left in its default SharedPreferences (same applicationId), once.
 * `custom-specboot/docs/data-model.md`, invariant 4: every legacy key is migrated or dropped on purpose.
 *
 * - `current_node` → migrated into [NodeCacheDS], then removed.
 * - Other legacy keys are left untouched until the feature that owns them is migrated.
 */
class LegacyDataMigration(
    private val legacyPrefs: Settings,
    private val nodeCacheDS: NodeCacheDS,
    private val json: Json,
) {
    companion object {
        /** Name of the legacy app's default SharedPreferences file is `<package>_preferences`. */
        const val LEGACY_CURRENT_NODE = "net.mercadosocial.moneda.current_node"
    }

    fun migrate() {
        migrateCurrentNode()
    }

    private fun migrateCurrentNode() {
        val raw = legacyPrefs.getStringOrNull(LEGACY_CURRENT_NODE) ?: return
        if (nodeCacheDS.getSelectedNode() == null) {
            try {
                nodeCacheDS.setSelectedNode(json.decodeFromString(NodeResponse.serializer(), raw).toDomainNode())
            } catch (e: SerializationException) {
                Logger.w(e) { "Dropping unreadable legacy current_node" }
            } catch (e: IllegalArgumentException) {
                Logger.w(e) { "Dropping unreadable legacy current_node" }
            }
        }
        legacyPrefs.remove(LEGACY_CURRENT_NODE)
    }
}
