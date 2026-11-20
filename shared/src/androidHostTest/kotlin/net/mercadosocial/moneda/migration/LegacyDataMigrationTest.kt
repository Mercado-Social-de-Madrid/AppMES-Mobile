package net.mercadosocial.moneda.migration

import com.russhwolf.settings.MapSettings
import net.mercadosocial.moneda.features.nodes.data.NodeCacheDS
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LegacyDataMigrationTest {

    private val legacyPrefs = MapSettings()
    private val nodeCacheDS = NodeCacheDS(MapSettings(), testJson)
    private val migration = LegacyDataMigration(legacyPrefs, nodeCacheDS, testJson)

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
}
