package net.mercadosocial.moneda.util

import kotlin.test.Test
import kotlin.test.assertEquals

class LanguageProviderTest {

    @Test
    fun supportedLanguagesAreKept() {
        assertEquals("eu", toSupportedLanguage("eu"))
        assertEquals("eu", toSupportedLanguage("eu-ES"))
        assertEquals("es", toSupportedLanguage("es_ES"))
    }

    @Test
    fun anythingElseFallsBackToSpanish() {
        assertEquals("es", toSupportedLanguage("fr"))
        assertEquals("es", toSupportedLanguage(""))
        assertEquals("es", toSupportedLanguage(null))
    }
}
