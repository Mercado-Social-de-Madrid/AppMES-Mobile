package net.mercadosocial.moneda.util

import android.app.LocaleManager
import android.content.Context
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.runner.RunWith
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runs on a device, on both paths of [AndroidLanguageProvider]: `LocaleManager` (Android 13+) and
 * `AppCompatDelegate` (below 13). Run it on an API 33+ and an API < 33 device.
 */
@RunWith(AndroidJUnit4::class)
class AndroidLanguageProviderTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val provider = AndroidLanguageProvider(context)

    /** What the system per-app language setting (13+) or an in-app picker (below 13) does. */
    private fun setAppLanguage(tags: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tags)
        } else {
            instrumentation.runOnMainSync { AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags)) }
        }
    }

    @After
    fun reset() = setAppLanguage("")

    /** Design D8: with no per-app language, the system language when supported, otherwise Spanish. */
    @Test
    fun noPerAppLanguageFollowsTheSystemLanguage() {
        setAppLanguage("")
        val system = Resources.getSystem().configuration.locales[0].language
        assertEquals(if (system == "eu") "eu" else "es", provider.currentLanguage())
    }

    @Test
    fun basqueIsRead() {
        setAppLanguage("eu-ES")
        assertEquals("eu", provider.currentLanguage())
    }

    @Test
    fun setLanguageIsReadBackAtOnce() {
        instrumentation.runOnMainSync { provider.setLanguage("eu") }
        assertEquals("eu", provider.currentLanguage())
        instrumentation.runOnMainSync { provider.setLanguage("es") }
        assertEquals("es", provider.currentLanguage())
    }

    @Test
    fun unsupportedLanguageFallsBackToSpanish() {
        setAppLanguage("fr-FR")
        assertEquals("es", provider.currentLanguage())
    }
}
