package net.mercadosocial.moneda.database

import androidx.room3.ColumnTypeConverter
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** `List<String>` columns (ids) stored as a JSON array: ids are free text, so no separator is safe. */
class StringListConverter {
    private val serializer = ListSerializer(String.serializer())

    @ColumnTypeConverter
    fun fromList(value: List<String>): String = Json.encodeToString(serializer, value)

    @ColumnTypeConverter
    fun toList(value: String): List<String> = Json.decodeFromString(serializer, value)
}
