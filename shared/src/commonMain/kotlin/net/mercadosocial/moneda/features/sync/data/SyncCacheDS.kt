package net.mercadosocial.moneda.features.sync.data

import co.touchlab.kermit.Logger
import com.russhwolf.settings.ObservableSettings
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.features.sync.domain.ContentScope

class SyncCacheDS(
    private val settings: ObservableSettings,
    private val json: Json,
) {
    companion object {
        const val LAST_SCOPE = "last_content_scope"
    }

    fun getLastScope(): ContentScope? = settings.getStringOrNull(LAST_SCOPE)?.let { raw ->
        try {
            json.decodeFromString(ContentScope.serializer(), raw)
        } catch (e: SerializationException) {
            Logger.w(e) { "Discarding unreadable $LAST_SCOPE" }
            null
        }
    }

    fun setLastScope(value: ContentScope) {
        settings.putString(LAST_SCOPE, json.encodeToString(ContentScope.serializer(), value))
    }
}
