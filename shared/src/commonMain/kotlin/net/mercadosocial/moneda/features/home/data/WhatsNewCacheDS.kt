package net.mercadosocial.moneda.features.home.data

import com.russhwolf.settings.ObservableSettings

/** Which version's "What's new" notes were last shown on this device. */
class WhatsNewCacheDS(private val settings: ObservableSettings) {
    companion object {
        const val SEEN_VERSION_CODE = "whats_new_seen_version_code"
    }

    fun getSeenVersionCode(): Long = settings.getLong(SEEN_VERSION_CODE, 0)

    fun setSeenVersionCode(value: Long) = settings.putLong(SEEN_VERSION_CODE, value)
}
