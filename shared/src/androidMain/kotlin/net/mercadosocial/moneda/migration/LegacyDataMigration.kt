package net.mercadosocial.moneda.migration

import co.touchlab.kermit.Logger
import com.russhwolf.settings.Settings
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.api.ApiEndpoint
import net.mercadosocial.moneda.features.nodes.data.NodeCacheDS
import net.mercadosocial.moneda.features.nodes.data.NodeResponse
import net.mercadosocial.moneda.features.nodes.data.toDomainNode

/**
 * Migrates data the legacy Java app left in its default SharedPreferences (same applicationId), once.
 * `custom-specboot/docs/data-model.md`, invariant 4: every legacy key is migrated or dropped on purpose.
 *
 * - `current_node` → migrated into [NodeCacheDS] (with its menu fields), then removed.
 * - `last_version_changes_seen` → dropped: the app keeps its own "What's new" record.
 * - `shared_categories_saved`, `shared_entities_cache` → dropped: caches the first sync replaces (Room).
 * - Other legacy keys are left untouched until the feature that owns them is migrated.
 */
class LegacyDataMigration(
    private val legacyPrefs: Settings,
    private val nodeCacheDS: NodeCacheDS,
    private val json: Json,
    private val apiEndpoint: ApiEndpoint,
) {
    companion object {
        /** Name of the legacy app's default SharedPreferences file is `<package>_preferences`. */
        const val LEGACY_CURRENT_NODE = "net.mercadosocial.moneda.current_node"
        /** Written without the package prefix by the legacy `VersionChangesUtil`. */
        const val LEGACY_LAST_VERSION_CHANGES_SEEN = "last_version_changes_seen"
        /** Legacy categories cache (JSON list, `CategoriesInteractor`). */
        const val LEGACY_CATEGORIES_SAVED = "net.mercadosocial.moneda.shared_categories_saved"
        /** Legacy entities cache (JSON list, `EntityInteractor`); can be about 1 MB. */
        const val LEGACY_ENTITIES_CACHE = "net.mercadosocial.moneda.shared_entities_cache"
    }

    fun migrate() {
        migrateCurrentNode()
        legacyPrefs.remove(LEGACY_LAST_VERSION_CHANGES_SEEN)
        legacyPrefs.remove(LEGACY_CATEGORIES_SAVED)
        legacyPrefs.remove(LEGACY_ENTITIES_CACHE)
    }

    private fun migrateCurrentNode() {
        val raw = legacyPrefs.getStringOrNull(LEGACY_CURRENT_NODE) ?: return
        if (nodeCacheDS.getSelectedNode() == null) {
            try {
                nodeCacheDS.setSelectedNode(json.decodeFromString(NodeResponse.serializer(), raw).toDomainNode(apiEndpoint.mediaUrl))
            } catch (e: SerializationException) {
                Logger.w(e) { "Dropping unreadable legacy current_node" }
            } catch (e: IllegalArgumentException) {
                Logger.w(e) { "Dropping unreadable legacy current_node" }
            }
        }
        legacyPrefs.remove(LEGACY_CURRENT_NODE)
    }
}
