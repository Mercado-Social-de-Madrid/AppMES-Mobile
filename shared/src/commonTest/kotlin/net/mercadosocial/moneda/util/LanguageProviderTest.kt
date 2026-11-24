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

    /** Spec `app-language`, "Language choice persists" (design D8): a per-app choice wins, else the phone's language. */
    @Test
    fun aPerAppChoiceWinsOverThePhone() {
        assertEquals("eu", resolveAppLanguage(appLocale = "eu-ES", systemLocale = "es-ES"))
        assertEquals("es", resolveAppLanguage(appLocale = "es", systemLocale = "eu-ES"))
    }

    @Test
    fun withoutAChoiceASupportedPhoneLanguageIsFollowed() {
        assertEquals("eu", resolveAppLanguage(appLocale = null, systemLocale = "eu-ES"))
        assertEquals("eu", resolveAppLanguage(appLocale = "", systemLocale = "eu"))
    }

    @Test
    fun withoutAChoiceAnyOtherPhoneLanguageGivesSpanish() {
        assertEquals("es", resolveAppLanguage(appLocale = null, systemLocale = "en-GB"))
        assertEquals("es", resolveAppLanguage(appLocale = null, systemLocale = null))
    }

    /** The resources fall back to the default (Spanish) `values/` for it, so the app language must too. */
    @Test
    fun anUnsupportedPerAppLocaleGivesSpanishNotThePhoneLanguage() {
        assertEquals("es", resolveAppLanguage(appLocale = "fr-FR", systemLocale = "eu-ES"))
    }
}
