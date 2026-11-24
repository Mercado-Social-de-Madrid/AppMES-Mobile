package net.mercadosocial.moneda.features.entities.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The instance's map style guard (design D2): a bad `mapStyleUrl` fails at startup, like `ApiEndpoint`. */
class MapStyleTest {

    @Test
    fun acceptsAnHttpsStyleUrl() {
        assertEquals("https://tiles.example.org/styles/liberty", MapStyle("https://tiles.example.org/styles/liberty").url)
    }

    @Test
    fun rejectsHttp() {
        assertFailsWith<IllegalArgumentException> { MapStyle("http://tiles.example.org/styles/liberty") }
    }

    @Test
    fun rejectsBlank() {
        assertFailsWith<IllegalArgumentException> { MapStyle("") }
        assertFailsWith<IllegalArgumentException> { MapStyle("   ") }
    }

    @Test
    fun rejectsSomethingThatIsNotAUrl() {
        assertFailsWith<IllegalArgumentException> { MapStyle("liberty") }
        assertFailsWith<IllegalArgumentException> { MapStyle("https://") }
        assertFailsWith<IllegalArgumentException> { MapStyle("https:// tiles.example.org/style.json") }
    }
}
