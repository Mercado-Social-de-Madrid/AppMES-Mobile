package net.mercadosocial.moneda.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

/**
 * First preferred language of the app, mapped to "es" or "eu".
 *
 * The choice is stored as the app's `AppleLanguages` user default, which is what iOS Settings' per-app language
 * writes and what `NSLocale.preferredLanguages` (and so Compose resources) reads.
 */
class IosLanguageProvider : LanguageProvider {

    private val _language = MutableStateFlow(currentLanguage())

    /** The app language, for `MainViewController` to rebuild the UI when it changes (design D5). iOS only. */
    val language: StateFlow<String> = _language.asStateFlow()

    /**
     * Read from the `AppleLanguages` user default, which [setLanguage] writes, so the new value is returned at once
     * (the interface's contract: the sync that follows asks for the new content language). With no app value it
     * resolves to the device's list, as `NSLocale.preferredLanguages`, which may only follow a change on the next
     * launch; that list is the fallback.
     */
    override fun currentLanguage(): String {
        val appleLanguages = NSUserDefaults.standardUserDefaults.stringArrayForKey(APPLE_LANGUAGES)
        val first = appleLanguages?.firstOrNull() as? String ?: NSLocale.preferredLanguages.firstOrNull() as? String
        return toSupportedLanguage(first)
    }

    override fun setLanguage(language: String) {
        NSUserDefaults.standardUserDefaults.setObject(listOf(language), forKey = APPLE_LANGUAGES)
        _language.value = language
    }

    private companion object {
        const val APPLE_LANGUAGES = "AppleLanguages"
    }
}
