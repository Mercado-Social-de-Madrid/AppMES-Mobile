package net.mercadosocial.moneda.features.entities.domain

import net.mercadosocial.moneda.features.categories.domain.Category
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Characterization of the legacy filter rules (`FilterEntitiesPresenter`, `EntitiesPresenter`) plus the new order. */
class EntitiesRulesTest {

    private val all = setOf("a", "b", "c")

    @Test
    fun blankTextIsNoTextFilter() {
        val filter = EntitiesFilter(text = "   ").normalized(all)
        assertEquals("", filter.text)
        assertNull(filter.searchText)
        assertFalse(filter.isActive)
    }

    @Test
    fun textIsTrimmed() {
        assertEquals("pan", EntitiesFilter(text = " pan ").normalized(all).text)
    }

    @Test
    fun allCategoriesCheckedIsNoCategoryFilter() {
        assertEquals(emptySet(), EntitiesFilter(categoryIds = all).normalized(all).categoryIds)
        assertEquals(setOf("a"), EntitiesFilter(categoryIds = setOf("a")).normalized(all).categoryIds)
        assertEquals(setOf("a"), EntitiesFilter(categoryIds = setOf("a")).normalized(emptySet()).categoryIds)  // categories not stored yet
    }

    @Test
    fun serverSideAndActive() {
        assertTrue(EntitiesFilter(text = "pan").isServerSide)
        assertTrue(EntitiesFilter(categoryIds = setOf("a")).isServerSide)
        assertFalse(EntitiesFilter(withBenefits = true, withBadge = true).isServerSide)

        assertFalse(EntitiesFilter().isActive)
        assertTrue(EntitiesFilter(withBenefits = true).isActive)
        assertTrue(EntitiesFilter(withBadge = true).isActive)
        assertTrue(EntitiesFilter(text = "pan").isActive)
    }

    private val benefit = Provider(id = "1", name = "Benefit", hasActiveBenefit = true)
    private val badge = Provider(id = "2", name = "Badge", balanceUrl = "https://example.org/balance/1")
    private val both = Provider(id = "3", name = "Both", hasActiveBenefit = true, balanceUrl = "https://example.org/balance/3")
    private val neither = Provider(id = "4", name = "Neither")
    private val providers = listOf(benefit, badge, both, neither)

    @Test
    fun localFilters() {
        assertEquals(providers, providers.applyLocalFilters(EntitiesFilter()))
        assertEquals(listOf(benefit, both), providers.applyLocalFilters(EntitiesFilter(withBenefits = true)))
        assertEquals(listOf(badge, both), providers.applyLocalFilters(EntitiesFilter(withBadge = true)))
        assertEquals(listOf(both), providers.applyLocalFilters(EntitiesFilter(withBenefits = true, withBadge = true)))
    }

    @Test
    fun localFiltersIgnoreTheServerCriteria() {
        assertEquals(providers, providers.applyLocalFilters(EntitiesFilter(text = "pan", categoryIds = setOf("a"))))
    }

    private val many = (1..62).map { Provider(id = "id-$it", name = "Entity $it") }

    @Test
    fun sameSeedGivesTheSameOrder() {
        assertEquals(many.inSessionOrder(42).map { it.id }, many.shuffled().inSessionOrder(42).map { it.id })
    }

    @Test
    fun differentSeedsGiveDifferentOrders() {
        val orders = (1L..20L).map { seed -> many.inSessionOrder(seed).map { it.id } }.toSet()
        assertEquals(20, orders.size)
        assertNotEquals(many.map { it.id }, many.inSessionOrder(7).map { it.id })   // not the stored order
    }

    @Test
    fun orderIsNotClustered() {
        // Similar ids must not stay together: of 61 neighbouring pairs, only a few may stay neighbours.
        val ordered = many.inSessionOrder(1234).map { it.id }
        val keptNeighbours = (1 until 62).count { n ->
            abs(ordered.indexOf("id-$n") - ordered.indexOf("id-${n + 1}")) == 1
        }
        assertTrue(keptNeighbours < 10, "kept $keptNeighbours neighbours")
    }

    @Test
    fun addingOrRemovingAnEntityKeepsTheOthersRelativeOrder() {
        val before = many.inSessionOrder(99).map { it.id }
        val added = (many + Provider(id = "new", name = "New")).inSessionOrder(99).map { it.id }
        val removed = many.filterNot { it.id == "id-10" }.inSessionOrder(99).map { it.id }

        assertEquals(before, added - "new")
        assertEquals(before - "id-10", removed)
    }

    @Test
    fun categoriesText() {
        val provider = Provider(
            id = "1",
            name = "X",
            categories = listOf(
                Category(id = "a", name = "Alimentación"),
                Category(id = "b", name = "Librería"),
            ),
        )
        assertEquals("Alimentación, Librería", provider.categoriesText)
    }
}
