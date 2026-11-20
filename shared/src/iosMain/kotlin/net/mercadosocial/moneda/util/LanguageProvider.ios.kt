package net.mercadosocial.moneda.util

import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages

/** First preferred language of the device, mapped to "es" or "eu". */
class IosLanguageProvider : LanguageProvider {
    override fun currentLanguage(): String =
        toSupportedLanguage(NSLocale.preferredLanguages.firstOrNull() as? String)
}
