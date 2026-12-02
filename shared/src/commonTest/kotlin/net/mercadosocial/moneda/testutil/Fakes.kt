package net.mercadosocial.moneda.testutil

import net.mercadosocial.moneda.util.AppInfo
import net.mercadosocial.moneda.util.LanguageProvider
import net.mercadosocial.moneda.util.SecureStorage

class FakeSecureStorage(initial: Map<String, String> = emptyMap()) : SecureStorage {
    val values = initial.toMutableMap()
    override fun getString(key: String): String? = values[key]
    override fun putString(key: String, value: String) { values[key] = value }
    override fun remove(key: String) { values.remove(key) }
}

/** [current] is the app language; setting it directly stands for a change made outside the app (system settings). */
class FakeLanguageProvider(var current: String = "es") : LanguageProvider {
    /** Every language passed to [setLanguage], in order. */
    val setCalls = mutableListOf<String>()
    override fun currentLanguage(): String = current
    override fun setLanguage(language: String) {
        setCalls += language
        current = language
    }
}

class FakeAppInfo(override val versionName: String = "5.0.0", override val versionCode: Long = 1002) : AppInfo
