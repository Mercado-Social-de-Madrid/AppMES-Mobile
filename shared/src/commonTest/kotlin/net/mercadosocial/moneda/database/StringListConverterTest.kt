package net.mercadosocial.moneda.database

import kotlin.test.Test
import kotlin.test.assertEquals

class StringListConverterTest {

    private val converter = StringListConverter()

    @Test
    fun roundTrip() {
        listOf(emptyList(), listOf("a"), listOf("49945271-0027", "with, comma", "quote\"")).forEach { list ->
            assertEquals(list, converter.toList(converter.fromList(list)))
        }
    }

    @Test
    fun storedAsAJsonArray() {
        assertEquals("""["a","b"]""", converter.fromList(listOf("a", "b")))
    }
}
