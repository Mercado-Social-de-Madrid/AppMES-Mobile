package net.mercadosocial.moneda.util

/** Language used when the app language is not supported or not set. */
const val DEFAULT_LANGUAGE = "es"

/** Languages the app is translated into. */
val SUPPORTED_LANGUAGES = listOf("es", "eu")

interface LanguageProvider {
    /** The app's current language code: "es" or "eu". `ContentLanguageProvider` applies the node's fallback. */
    fun currentLanguage(): String
}

/** Maps any language tag ("eu-ES", "fr", "") to a supported app language. */
fun toSupportedLanguage(languageTag: String?): String {
    val language = languageTag?.substringBefore('-')?.substringBefore('_')?.lowercase()
    return if (language in SUPPORTED_LANGUAGES) language!! else DEFAULT_LANGUAGE
}
