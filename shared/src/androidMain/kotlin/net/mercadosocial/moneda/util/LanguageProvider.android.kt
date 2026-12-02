package net.mercadosocial.moneda.util

import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * The first per-app locale, otherwise the phone's language, mapped to "es" or "eu" ([resolveAppLanguage], design D8;
 * the legacy `LangUtils.getCurrentLang()` gave "es" with no per-app locale, user decision 2026-11-24).
 *
 * On Android 13+ the per-app locale is read from [LocaleManager]: `AppCompatDelegate.getApplicationLocales()`
 * returns an empty list there until an `AppCompatActivity` has been created. Below 13 AppCompat's own value is used.
 *
 * Setting it mirrors the reading. On 13+ it goes to [LocaleManager]: the system keeps it and recreates the activity.
 * AppCompat's `setApplicationLocales` would do the same, but only through the context of a live `AppCompatActivity`,
 * and silently does nothing without one (AppCompat 1.8, found by the device test). Below 13 it goes to AppCompat,
 * as in the legacy app: AppCompat stores it in its own file (`autoStoreLocales` in the manifest) and recreates the
 * `AppCompatActivity`s. Keeping AppCompat's storage means a choice made in the legacy app is read back after the
 * update (inventory §5.3).
 */
class AndroidLanguageProvider(private val context: Context) : LanguageProvider {
    override fun currentLanguage(): String {
        val appLocale = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales?.get(0)?.language
        } else {
            AppCompatDelegate.getApplicationLocales()[0]?.language
        }
        // The system's own configuration: unlike the app's resources, it ignores the per-app override.
        val systemLocale = Resources.getSystem().configuration.locales[0]?.language
        return resolveAppLanguage(appLocale, systemLocale)
    }

    override fun setLanguage(language: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)?.applicationLocales = LocaleList.forLanguageTags(language)
        } else {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language))
        }
    }
}
