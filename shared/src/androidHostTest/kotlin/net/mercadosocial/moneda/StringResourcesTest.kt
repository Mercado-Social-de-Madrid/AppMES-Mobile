package net.mercadosocial.moneda

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every user-visible string exists in Spanish (default) and Basque (frontend-standards, Localization). */
class StringResourcesTest {

    private fun keys(dir: String): Set<String> {
        val file = File("src/commonMain/composeResources/$dir/strings.xml")       // tests run from the module dir
        assertTrue(file.exists(), "missing ${file.absolutePath}")
        return Regex("""<string name="([^"]+)"""").findAll(file.readText()).map { it.groupValues[1] }.toSet()
    }

    @Test
    fun spanishAndBasqueDefineTheSameKeys() {
        val es = keys("values")
        val eu = keys("values-eu")

        assertEquals(emptySet(), es - eu, "missing in Basque")
        assertEquals(emptySet(), eu - es, "missing in Spanish")
    }
}
