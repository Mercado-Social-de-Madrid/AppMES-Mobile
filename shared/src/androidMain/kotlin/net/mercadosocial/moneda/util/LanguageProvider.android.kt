package net.mercadosocial.moneda.util

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate

/**
 * Same rule as the legacy `LangUtils.getCurrentLang()`: first per-app locale, otherwise "es".
 *
 * On Android 13+ the per-app locale is read from [LocaleManager]: `AppCompatDelegate.getApplicationLocales()`
 * returns an empty list there unless an `AppCompatActivity` exists, and `MainActivity` is a
 * `ComponentActivity`. Below 13 AppCompat's own value is used (set by an in-app language picker).
 */
class AndroidLanguageProvider(private val context: Context) : LanguageProvider {
    override fun currentLanguage(): String {
        val language = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales?.get(0)?.language
        } else {
            AppCompatDelegate.getApplicationLocales()[0]?.language
        }
        return toSupportedLanguage(language)
    }
}
