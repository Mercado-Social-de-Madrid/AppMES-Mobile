package net.mercadosocial.moneda.util

import com.russhwolf.settings.ExperimentalSettingsImplementation
import com.russhwolf.settings.KeychainSettings

/** Keychain-backed secure storage. */
@OptIn(ExperimentalSettingsImplementation::class)
class IosSecureStorage : SecureStorage {

    private val keychain = KeychainSettings(service = "net.mercadosocial.moneda.secure")

    override fun getString(key: String): String? = keychain.getStringOrNull(key)
    override fun putString(key: String, value: String) = keychain.putString(key, value)
    override fun remove(key: String) = keychain.remove(key)
}
