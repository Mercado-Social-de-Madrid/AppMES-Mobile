package net.mercadosocial.moneda.features.nodes.data

import com.russhwolf.settings.MapSettings
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.testutil.FakeLanguageProvider
import kotlin.test.Test
import kotlin.test.assertEquals

class ContentLanguageProviderTest {

    private val nodeCacheDS = NodeCacheDS(MapSettings(), Json)
    private val languageProvider = FakeLanguageProvider("eu")
    private val provider = ContentLanguageProvider(nodeCacheDS, languageProvider)

    private fun node(vararg langs: String) = Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = langs.toList())

    @Test
    fun basqueIsKeptWhenTheNodeEnablesIt() {
        nodeCacheDS.setSelectedNode(node("es", "eu"))
        assertEquals("eu", provider.current())
    }

    @Test
    fun fallsBackToSpanishWhenTheNodeDoesNotEnableTheAppLanguage() {
        nodeCacheDS.setSelectedNode(node("es"))
        assertEquals("es", provider.current())
    }

    @Test
    fun usesTheAppLanguageWhileNoNodeIsSelected() {
        assertEquals("eu", provider.current())
    }
}
