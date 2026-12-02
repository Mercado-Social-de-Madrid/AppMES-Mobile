package net.mercadosocial.moneda.migration

import com.russhwolf.settings.MapSettings
import net.mercadosocial.moneda.features.auth.data.AuthRemoteDS
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.auth.data.SessionCacheDS
import net.mercadosocial.moneda.features.auth.data.StoredAccount
import net.mercadosocial.moneda.features.membercard.data.MemberCardLocalDS
import net.mercadosocial.moneda.features.onboarding.data.OnboardingLocalDS
import net.mercadosocial.moneda.fixtures.LEGACY_USER_DATA_ENTITY_JSON
import net.mercadosocial.moneda.fixtures.LEGACY_USER_DATA_PERSON_JSON
import net.mercadosocial.moneda.testutil.TestEnvironment
import net.mercadosocial.moneda.features.nodes.data.NodeCacheDS
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LegacyDataMigrationTest {

    private val legacyPrefs = MapSettings()
    private val nodeCacheDS = NodeCacheDS(MapSettings(), testJson)
    private val env = TestEnvironment()
    private val sessionCacheDS = SessionCacheDS(env.settings, testJson)
    private val authRepository = AuthRepository(AuthRemoteDS(env.client), sessionCacheDS, env.sessionHolder, testApiEndpoint)
    private val memberCardLocalDS = MemberCardLocalDS(env.settings)
    private val onboardingLocalDS = OnboardingLocalDS(env.settings)
    private val migration =
        LegacyDataMigration(legacyPrefs, nodeCacheDS, testJson, testApiEndpoint, authRepository, memberCardLocalDS, onboardingLocalDS)

    /** Shape written by the legacy app (Gson over `model/Node.java`), trimmed. */
    private val legacyNavarra = """
        {"id":3,"name":"Navarra","shortname":"nav","visible":true,"latitude":42.8,"longitude":-1.6,
         "preferred_locale":"es","enabled_langs":["es","eu"],"social_profiles":[]}
    """.trimIndent()

    @Test
    fun legacyNodeBecomesTheSelectedNode() {
        legacyPrefs.putString(LegacyDataMigration.LEGACY_CURRENT_NODE, legacyNavarra)

        migration.migrate()

        assertEquals(Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu")), nodeCacheDS.getSelectedNode())
        assertNull(legacyPrefs.getStringOrNull(LegacyDataMigration.LEGACY_CURRENT_NODE))
    }

    @Test
    fun legacyNodeKeepsItsMenuFields() {
        // Gson over `model/Node.java` writes the API names (`@SerializedName`).
        legacyPrefs.putString(LegacyDataMigration.LEGACY_CURRENT_NODE, """
            {"id":2,"name":"Madrid","shortname":"mad","visible":true,"contact_email":"info@example.org",
             "webpage_link":"https://example.org/","info_page_url":"https://example.org/info",
             "self_register_allowed":true,"member_card_enabled":false,
             "social_profiles":[{"name":"Youtube","url":"https://youtube.com/x","logo":"logos_redes_sociales/youtube.png"}]}
        """.trimIndent())

        migration.migrate()

        val madrid = nodeCacheDS.getSelectedNode()!!
        assertEquals("info@example.org", madrid.contactEmail)
        assertEquals("https://example.org/", madrid.webpageLink)
        assertEquals("https://example.org/info", madrid.infoPageUrl)
        assertEquals(true, madrid.selfRegisterAllowed)
        assertFalse(madrid.memberCardEnabled)
        assertEquals("${TEST_BASE_URL}media/logos_redes_sociales/youtube.png", madrid.socialProfiles.single().logoUrl)
    }

    @Test
    fun legacyVersionChangesRecordIsDropped() {
        legacyPrefs.putInt(LegacyDataMigration.LEGACY_LAST_VERSION_CHANGES_SEEN, 1002)

        migration.migrate()

        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_LAST_VERSION_CHANGES_SEEN))
    }

    @Test
    fun legacyCategoriesAndEntitiesCachesAreDropped() {
        legacyPrefs.putString(LegacyDataMigration.LEGACY_CATEGORIES_SAVED, """[{"id":"a","name":"A"}]""")
        legacyPrefs.putString(LegacyDataMigration.LEGACY_ENTITIES_CACHE, """[{"id":"x","name":"X"}]""")

        migration.migrate()

        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_CATEGORIES_SAVED))
        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_ENTITIES_CACHE))
    }

    /** Spec `push-notifications`, "Legacy push preferences are dropped". */
    @Test
    fun legacyPushPreferencesAreDropped() {
        legacyPrefs.putBoolean(LegacyDataMigration.LEGACY_TOKEN_FIREBASE_SENT, true)
        legacyPrefs.putBoolean(LegacyDataMigration.LEGACY_FORCE_SEND_TOKEN, false)
        legacyPrefs.putBoolean(LegacyDataMigration.LEGACY_MULTILANG_TOPICS_UPDATED, true)

        migration.migrate()

        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_TOKEN_FIREBASE_SENT))
        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_FORCE_SEND_TOKEN))
        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_MULTILANG_TOPICS_UPDATED))
    }

    @Test
    fun absentLegacyPushPreferencesChangeNothing() {
        legacyPrefs.putString("unrelated", "kept")

        migration.migrate()

        assertEquals(setOf("unrelated"), legacyPrefs.keys)
    }

    @Test
    fun legacyUpdateLibraryVersionIsDropped() {
        legacyPrefs.putInt(LegacyDataMigration.LEGACY_LAST_VERSION_NOTIFIED, 4080)

        migration.migrate()

        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_LAST_VERSION_NOTIFIED))
    }

    @Test
    fun legacyNodeWithoutEnabledLangsIsSpanishOnly() {
        // node_mad.json, the legacy default, has no enabled_langs.
        legacyPrefs.putString(LegacyDataMigration.LEGACY_CURRENT_NODE, """{"id":2,"name":"Madrid","shortname":"mad","visible":false}""")

        migration.migrate()

        assertEquals(listOf("es"), nodeCacheDS.getSelectedNode()?.enabledLangs)
    }

    @Test
    fun unreadableLegacyValueIsRemovedAndIgnored() {
        legacyPrefs.putString(LegacyDataMigration.LEGACY_CURRENT_NODE, "{not json")

        migration.migrate()

        assertNull(nodeCacheDS.getSelectedNode())
        assertNull(legacyPrefs.getStringOrNull(LegacyDataMigration.LEGACY_CURRENT_NODE))
    }

    @Test
    fun absentLegacyValueChangesNothing() {
        migration.migrate()

        assertNull(nodeCacheDS.getSelectedNode())
    }

    @Test
    fun aNodeAlreadySelectedInTheNewAppWins() {
        val madrid = Node(id = 2, name = "Madrid", shortname = "mad")
        nodeCacheDS.setSelectedNode(madrid)
        legacyPrefs.putString(LegacyDataMigration.LEGACY_CURRENT_NODE, legacyNavarra)

        migration.migrate()

        assertEquals(madrid, nodeCacheDS.getSelectedNode())
        assertNull(legacyPrefs.getStringOrNull(LegacyDataMigration.LEGACY_CURRENT_NODE))
    }

    @Test
    fun legacyPersonSessionIsMigrated() {
        legacyPrefs.putString(LegacyDataMigration.LEGACY_USER_DATA, LEGACY_USER_DATA_PERSON_JSON)

        migration.migrate()

        assertEquals("LEGACY_API_KEY", env.sessionHolder.authToken.value)            // into the (fake) secure storage
        val account = sessionCacheDS.getAccount()!!
        assertEquals("persona@example.org", account.username)
        assertEquals("1234", account.memberId)
        assertEquals(true, account.isGuestAccount)
        assertEquals("2027-01-31", account.guestExpirationDate)
        assertNull(legacyPrefs.getStringOrNull(LegacyDataMigration.LEGACY_USER_DATA))  // the plain-text token is gone
    }

    @Test
    fun legacyEntitySessionIsMigrated() {
        legacyPrefs.putString(LegacyDataMigration.LEGACY_USER_DATA, LEGACY_USER_DATA_ENTITY_JSON)

        migration.migrate()

        assertEquals(StoredAccount.TYPE_ENTITY, sessionCacheDS.getAccount()?.type)
        assertEquals("Entidad de Prueba", sessionCacheDS.getAccount()?.name)
        assertTrue(authRepository.isLoggedIn())
    }

    @Test
    fun unreadableLegacySessionIsRemovedAndLeavesTheUserLoggedOut() {
        legacyPrefs.putString(LegacyDataMigration.LEGACY_USER_DATA, "{not json")

        migration.migrate()

        assertFalse(authRepository.isLoggedIn())
        assertNull(legacyPrefs.getStringOrNull(LegacyDataMigration.LEGACY_USER_DATA))
    }

    @Test
    fun legacySessionWithoutTokenIsRemoved() {
        legacyPrefs.putString(LegacyDataMigration.LEGACY_USER_DATA, LEGACY_USER_DATA_PERSON_JSON.replace("LEGACY_API_KEY", ""))

        migration.migrate()

        assertFalse(authRepository.isLoggedIn())
        assertNull(legacyPrefs.getStringOrNull(LegacyDataMigration.LEGACY_USER_DATA))
    }

    @Test
    fun anExistingSessionIsNotOverwritten() {
        authRepository.storeSession("CURRENT_TOKEN", StoredAccount(name = "Current", username = "current@example.org"))
        legacyPrefs.putString(LegacyDataMigration.LEGACY_USER_DATA, LEGACY_USER_DATA_PERSON_JSON)

        migration.migrate()

        assertEquals("CURRENT_TOKEN", env.sessionHolder.authToken.value)
        assertEquals("Current", sessionCacheDS.getAccount()?.name)
        assertNull(legacyPrefs.getStringOrNull(LegacyDataMigration.LEGACY_USER_DATA))
    }

    @Test
    fun noLegacySessionLeavesTheUserLoggedOut() {
        migration.migrate()

        assertFalse(authRepository.isLoggedIn())
    }

    // --- Member card intro (U11, design D9) ---

    @Test
    fun legacyIntroSeenIsMigrated() {
        legacyPrefs.putBoolean(LegacyDataMigration.LEGACY_MEMBER_CARD_INTRO_SEEN, true)

        migration.migrate()

        assertTrue(memberCardLocalDS.isIntroSeen())
        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_MEMBER_CARD_INTRO_SEEN))
    }

    @Test
    fun legacyIntroNotSeenLeavesTheIntro() {
        legacyPrefs.putBoolean(LegacyDataMigration.LEGACY_MEMBER_CARD_INTRO_SEEN, false)

        migration.migrate()

        assertFalse(memberCardLocalDS.isIntroSeen())
        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_MEMBER_CARD_INTRO_SEEN))
    }

    @Test
    fun noLegacyIntroFlagLeavesTheIntro() {
        migration.migrate()

        assertFalse(memberCardLocalDS.isIntroSeen())
    }

    @Test
    fun unreadableLegacyIntroFlagIsDropped() {
        // `SharedPreferences.getBoolean` throws on a value of another type; `MapSettings` does not, so wrap it.
        val prefs = object : com.russhwolf.settings.Settings by legacyPrefs {
            override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
                if (key == LegacyDataMigration.LEGACY_MEMBER_CARD_INTRO_SEEN) throw ClassCastException("String")
                else legacyPrefs.getBoolean(key, defaultValue)
        }
        prefs.putString(LegacyDataMigration.LEGACY_MEMBER_CARD_INTRO_SEEN, "yes")

        LegacyDataMigration(prefs, nodeCacheDS, testJson, testApiEndpoint, authRepository, memberCardLocalDS, onboardingLocalDS).migrate()

        assertFalse(memberCardLocalDS.isIntroSeen())
        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_MEMBER_CARD_INTRO_SEEN))
    }

    // --- Onboarding (U15, design D6) ---

    @Test
    fun legacyIntroCompletedSkipsTheOnboarding() {
        legacyPrefs.putBoolean(LegacyDataMigration.LEGACY_INTRO_SEEN, true)

        migration.migrate()

        assertTrue(onboardingLocalDS.isCompleted())
        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_INTRO_SEEN))
    }

    @Test
    fun legacyIntroNotCompletedKeepsTheOnboarding() {
        legacyPrefs.putBoolean(LegacyDataMigration.LEGACY_INTRO_SEEN, false)

        migration.migrate()

        assertFalse(onboardingLocalDS.isCompleted())
        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_INTRO_SEEN))
    }

    @Test
    fun noLegacyIntroFlagKeepsTheOnboarding() {
        migration.migrate()

        assertFalse(onboardingLocalDS.isCompleted())
    }

    @Test
    fun unreadableLegacyIntroCompletedFlagIsDropped() {
        val prefs = object : com.russhwolf.settings.Settings by legacyPrefs {
            override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
                if (key == LegacyDataMigration.LEGACY_INTRO_SEEN) throw ClassCastException("String")
                else legacyPrefs.getBoolean(key, defaultValue)
        }
        prefs.putString(LegacyDataMigration.LEGACY_INTRO_SEEN, "yes")

        LegacyDataMigration(prefs, nodeCacheDS, testJson, testApiEndpoint, authRepository, memberCardLocalDS, onboardingLocalDS).migrate()

        assertFalse(onboardingLocalDS.isCompleted())
        assertFalse(legacyPrefs.hasKey(LegacyDataMigration.LEGACY_INTRO_SEEN))
    }

    @Test
    fun legacyNodeAndCompletedIntroTogether() {
        legacyPrefs.putString(LegacyDataMigration.LEGACY_CURRENT_NODE, legacyNavarra)
        legacyPrefs.putBoolean(LegacyDataMigration.LEGACY_INTRO_SEEN, true)

        migration.migrate()

        assertEquals(3L, nodeCacheDS.getSelectedNode()?.id)
        assertTrue(onboardingLocalDS.isCompleted())
    }
}
