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

class FakeLanguageProvider(var language: String = "es") : LanguageProvider {
    override fun currentLanguage(): String = language
}

class FakeAppInfo(override val versionName: String = "5.0.0", override val versionCode: Long = 1002) : AppInfo
