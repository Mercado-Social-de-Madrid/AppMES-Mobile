package net.mercadosocial.moneda.migration

import co.touchlab.kermit.Logger
import com.russhwolf.settings.Settings
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.auth.data.LoginData
import net.mercadosocial.moneda.features.auth.data.toStoredAccount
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
 * - `shared_user_data` → the session: token into `SecureStorage`, account into Settings (U7), then removed, which
 *   deletes the legacy plain-text token.
 * - Other legacy keys are left untouched until the feature that owns them is migrated.
 */
class LegacyDataMigration(
    private val legacyPrefs: Settings,
    private val nodeCacheDS: NodeCacheDS,
    private val json: Json,
    private val apiEndpoint: ApiEndpoint,
    private val authRepository: AuthRepository,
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
        /** Legacy session (Gson of `api/response/Data`: `api_key`, `username`, `person` or `entity`), token in plain text. */
        const val LEGACY_USER_DATA = "net.mercadosocial.moneda.shared_user_data"
    }

    fun migrate() {
        migrateCurrentNode()
        migrateSession()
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

    /** Design D8: a legacy session becomes the app's session, unless one already exists; the key always goes. */
    private fun migrateSession() {
        val raw = legacyPrefs.getStringOrNull(LEGACY_USER_DATA) ?: return
        if (!authRepository.isLoggedIn()) {
            try {
                val data = json.decodeFromString(LoginData.serializer(), raw)
                val token = data.apiKey?.takeIf { it.isNotBlank() }
                val account = data.toStoredAccount(username = data.username.orEmpty())
                if (token != null && account != null) authRepository.storeSession(token, account)
                else Logger.w { "Dropping a legacy session without token or account" }
            } catch (e: SerializationException) {
                Logger.w(e) { "Dropping unreadable legacy session" }
            } catch (e: IllegalArgumentException) {
                Logger.w(e) { "Dropping unreadable legacy session" }
            }
        }
        legacyPrefs.remove(LEGACY_USER_DATA)
    }
}
