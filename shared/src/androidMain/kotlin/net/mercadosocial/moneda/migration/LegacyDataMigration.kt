package net.mercadosocial.moneda.migration

import co.touchlab.kermit.Logger
import com.russhwolf.settings.Settings
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.auth.data.LoginData
import net.mercadosocial.moneda.features.auth.data.toStoredAccount
import net.mercadosocial.moneda.api.ApiEndpoint
import net.mercadosocial.moneda.features.membercard.data.MemberCardLocalDS
import net.mercadosocial.moneda.features.nodes.data.NodeCacheDS
import net.mercadosocial.moneda.features.nodes.data.NodeResponse
import net.mercadosocial.moneda.features.nodes.data.toDomainNode
import net.mercadosocial.moneda.features.onboarding.data.OnboardingLocalDS

/**
 * Migrates data the legacy Java app left in its default SharedPreferences (same applicationId), once.
 * `custom-specboot/docs/data-model.md`, invariant 4: every legacy key is migrated or dropped on purpose.
 *
 * - `current_node` → migrated into [NodeCacheDS] (with its menu fields), then removed.
 * - `last_version_changes_seen` → dropped: the app keeps its own "What's new" record.
 * - `shared_categories_saved`, `shared_entities_cache` → dropped: caches the first sync replaces (Room).
 * - `pref_last_version_notified` → dropped: the legacy update library's last notified version (U18); the update
 *   banner keeps its own dismissed version.
 * - `shared_user_data` → the session: token into `SecureStorage`, account into Settings (U7), then removed, which
 *   deletes the legacy plain-text token.
 * - `member_card_intro_seen` → `true` marks the member card intro as seen in [MemberCardLocalDS] (U11); the key is
 *   then removed, whatever its value.
 * - `shared_intro_seen_3` → `true` marks the onboarding as completed in [OnboardingLocalDS] (U15); the key is then
 *   removed, whatever its value.
 * - `shared_token_firebase_sent`, `shared_force_send_token_fcm_device`, `multilang_topics_updated` → dropped (U17):
 *   the token is never sent to the server, and `PushTopicsSync` does its own one-off topic cleanup.
 * - Other legacy keys are left untouched until the feature that owns them is migrated.
 */
class LegacyDataMigration(
    private val legacyPrefs: Settings,
    private val nodeCacheDS: NodeCacheDS,
    private val json: Json,
    private val apiEndpoint: ApiEndpoint,
    private val authRepository: AuthRepository,
    private val memberCardLocalDS: MemberCardLocalDS,
    private val onboardingLocalDS: OnboardingLocalDS,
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
        /** Written without the package prefix by the legacy `SimpleAppUpdate` library's `CheckAppUpdateWorker` (int). */
        const val LEGACY_LAST_VERSION_NOTIFIED = "pref_last_version_notified"
        /** Legacy session (Gson of `api/response/Data`: `api_key`, `username`, `person` or `entity`), token in plain text. */
        const val LEGACY_USER_DATA = "net.mercadosocial.moneda.shared_user_data"
        /** Legacy member card intro flag (boolean, `App.SHARED_MEMBER_CARD_INTRO_SEEN`). */
        const val LEGACY_MEMBER_CARD_INTRO_SEEN = "net.mercadosocial.moneda.member_card_intro_seen"
        /** Legacy first-launch intro flag (boolean, `App.SHARED_INTRO_SEEN`). */
        const val LEGACY_INTRO_SEEN = "net.mercadosocial.moneda.shared_intro_seen_3"
        /** Legacy push flags (booleans, `App.SHARED_TOKEN_FIREBASE_SENT` and friends), dropped (U17). */
        const val LEGACY_TOKEN_FIREBASE_SENT = "net.mercadosocial.moneda.shared_token_firebase_sent"
        const val LEGACY_FORCE_SEND_TOKEN = "net.mercadosocial.moneda.shared_force_send_token_fcm_device"
        const val LEGACY_MULTILANG_TOPICS_UPDATED = "net.mercadosocial.moneda.multilang_topics_updated"
    }

    fun migrate() {
        migrateCurrentNode()
        migrateSession()
        migrateMemberCardIntro()
        migrateIntroSeen()
        legacyPrefs.remove(LEGACY_LAST_VERSION_CHANGES_SEEN)
        legacyPrefs.remove(LEGACY_CATEGORIES_SAVED)
        legacyPrefs.remove(LEGACY_ENTITIES_CACHE)
        legacyPrefs.remove(LEGACY_LAST_VERSION_NOTIFIED)
        legacyPrefs.remove(LEGACY_TOKEN_FIREBASE_SENT)
        legacyPrefs.remove(LEGACY_FORCE_SEND_TOKEN)
        legacyPrefs.remove(LEGACY_MULTILANG_TOPICS_UPDATED)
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

    /** U11 design D9: legacy users who saw the intro do not see it again. */
    private fun migrateMemberCardIntro() {
        if (!legacyPrefs.hasKey(LEGACY_MEMBER_CARD_INTRO_SEEN)) return
        try {
            if (legacyPrefs.getBoolean(LEGACY_MEMBER_CARD_INTRO_SEEN, false)) memberCardLocalDS.setIntroSeen()
        } catch (e: ClassCastException) {
            // Not a boolean (never written so by the legacy app): drop it rather than fail every start.
            Logger.w(e) { "Dropping unreadable legacy member_card_intro_seen" }
        }
        legacyPrefs.remove(LEGACY_MEMBER_CARD_INTRO_SEEN)
    }

    /** U15 design D6: legacy users who completed the intro do not see the onboarding. */
    private fun migrateIntroSeen() {
        if (!legacyPrefs.hasKey(LEGACY_INTRO_SEEN)) return
        try {
            if (legacyPrefs.getBoolean(LEGACY_INTRO_SEEN, false)) onboardingLocalDS.setCompleted()
        } catch (e: ClassCastException) {
            Logger.w(e) { "Dropping unreadable legacy shared_intro_seen_3" }
        }
        legacyPrefs.remove(LEGACY_INTRO_SEEN)
    }
}
