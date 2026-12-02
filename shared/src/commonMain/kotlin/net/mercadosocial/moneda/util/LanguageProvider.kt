package net.mercadosocial.moneda.util

/** Language used when the app language is not supported or not set. */
const val DEFAULT_LANGUAGE = "es"

/**
 * Languages the app is translated into, in the order of the language dialog (legacy `language_codes`).
 * Keep in sync with `androidApp/src/main/res/xml/locales_config.xml` (Android 13+ per-app language setting) and
 * `CFBundleLocalizations` in `iosApp/iosApp/Info.plist`.
 */
val SUPPORTED_LANGUAGES = listOf("es", "eu")

/**
 * The app language: a per-app choice of one of [SUPPORTED_LANGUAGES], kept by the platform across launches; with no
 * choice, the phone's language when supported ([resolveAppLanguage]).
 */
interface LanguageProvider {
    /** The app's current language code: "es" or "eu". `ContentLanguageProvider` applies the node's fallback. */
    fun currentLanguage(): String

    /**
     * Makes [language] (one of [SUPPORTED_LANGUAGES]) the app language and stores it; [currentLanguage] returns it as
     * soon as this returns. Call it on the main thread. Android recreates the activity to apply it; on iOS
     * `MainViewController` rebuilds the UI.
     */
    fun setLanguage(language: String)
}

/** Maps any language tag ("eu-ES", "fr", "") to a supported app language. */
fun toSupportedLanguage(languageTag: String?): String {
    val language = languageTag?.substringBefore('-')?.substringBefore('_')?.lowercase()
    return if (language in SUPPORTED_LANGUAGES) language!! else DEFAULT_LANGUAGE
}

/**
 * The app language (design D8): the per-app locale when one is set ([appLocale], null or blank when not), otherwise
 * the phone's language ([systemLocale]), each mapped by [toSupportedLanguage]. So a phone in Basque without a
 * choice gives "eu", any other phone language gives "es", and an unsupported per-app locale gives "es" (the
 * resources fall back to the Spanish `values/` for it, not to the phone's language).
 */
fun resolveAppLanguage(appLocale: String?, systemLocale: String?): String =
    toSupportedLanguage(if (appLocale.isNullOrBlank()) systemLocale else appLocale)
