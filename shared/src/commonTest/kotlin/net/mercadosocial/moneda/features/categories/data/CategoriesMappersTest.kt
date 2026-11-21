package net.mercadosocial.moneda.features.categories.data

import net.mercadosocial.moneda.features.categories.domain.Category
import net.mercadosocial.moneda.fixtures.CATEGORIES_JSON
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CategoriesMappersTest {

    private val response = testJson.decodeFromString<List<CategoryResponse>>(CATEGORIES_JSON)

    @Test
    fun liveResponseParsesInApiOrder() {
        val rows = response.mapIndexed { index, item -> item.toDbCategory(position = index) }

        assertEquals(24, rows.size)
        assertEquals((0 until 24).toList(), rows.map { it.position })
        assertEquals("Agricultura / Ganadería", rows.first().name)
        assertEquals("#69c95f", rows.first().color)
    }

    @Test
    fun blankColourIsNull() {
        assertNull(CategoryResponse(id = "a", name = "A", color = " ").toDbCategory(position = 0).color)
        assertNull(CategoryResponse(id = "a", name = "A", color = null).toDbCategory(position = 0).color)
    }

    @Test
    fun entityMapsToDomain() {
        assertEquals(
            Category(id = "a", name = "A", color = "#fff"),
            CategoryEntity(id = "a", name = "A", color = "#fff", position = 3).toDomainCategory(),
        )
    }
}
