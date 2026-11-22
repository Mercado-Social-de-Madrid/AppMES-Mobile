package net.mercadosocial.moneda.database

import androidx.room3.ColumnTypeConverter
import co.touchlab.kermit.Logger
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.features.entities.data.ProviderDetails

/** `List<String>` columns (ids) stored as a JSON array: ids are free text, so no separator is safe. */
class StringListConverter {
    private val serializer = ListSerializer(String.serializer())

    @ColumnTypeConverter
    fun fromList(value: List<String>): String = Json.encodeToString(serializer, value)

    @ColumnTypeConverter
    fun toList(value: String): List<String> = Json.decodeFromString(serializer, value)
}

/**
 * A provider's detail fields (`ProviderEntity.details`) as JSON. Lenient, so a value written by an older or newer
 * version still decodes; one that does not reads as null ("not synced yet") instead of failing the whole query.
 */
class ProviderDetailsConverter {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }

    @ColumnTypeConverter
    fun fromDetails(value: ProviderDetails?): String? = value?.let { json.encodeToString(ProviderDetails.serializer(), it) }

    @ColumnTypeConverter
    fun toDetails(value: String?): ProviderDetails? = value?.let {
        try {
            json.decodeFromString(ProviderDetails.serializer(), it)
        } catch (e: SerializationException) {
            Logger.w(e) { "Discarding unreadable provider details" }
            null
        } catch (e: IllegalArgumentException) {
            Logger.w(e) { "Discarding unreadable provider details" }
            null
        }
    }
}
