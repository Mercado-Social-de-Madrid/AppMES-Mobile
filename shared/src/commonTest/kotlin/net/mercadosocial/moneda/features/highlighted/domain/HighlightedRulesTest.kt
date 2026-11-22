package net.mercadosocial.moneda.features.highlighted.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.features.offers.domain.Offer
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spec `highlighted`, "Highlighted list" (legacy `NoveltiesPresenter` + `Novelty.compareTo`). */
class HighlightedRulesTest {

    private val today = LocalDate(2026, 11, 22)

    private fun news(id: String, published: LocalDateTime?) =
        News.emptyNews().copy(id = id, title = id, publishedDate = published)

    private fun offer(id: String, published: LocalDateTime?, active: Boolean = true, endDate: LocalDate? = null) = Offer(
        id = id, title = id, descriptionHtml = null, bannerUrl = null, providerId = "p", providerName = "P",
        discountPercent = null, discountedPrice = null, endDate = endDate, publishedAt = published, active = active,
    )

    private fun keys(items: List<HighlightedItem>) = items.map { it.key }

    @Test
    fun offersAndNewsAreMergedNewestFirst() {
        val merged = mergeHighlighted(
            news = listOf(news("n1", LocalDateTime(2026, 11, 19, 9, 0))),
            offers = listOf(offer("o1", LocalDateTime(2026, 11, 20, 10, 9)), offer("o2", LocalDateTime(2026, 10, 1, 8, 0))),
            today = today,
        )

        assertEquals(listOf("offer:o1", "news:n1", "offer:o2"), keys(merged))
    }

    @Test
    fun expiredAndInactiveOffersAreLeftOut() {
        val merged = mergeHighlighted(
            news = listOf(news("n1", LocalDateTime(2026, 11, 19, 9, 0))),
            offers = listOf(
                offer("ended", LocalDateTime(2026, 11, 20, 0, 0), endDate = LocalDate(2026, 11, 21)),
                offer("inactive", LocalDateTime(2026, 11, 20, 0, 0), active = false),
                offer("today", LocalDateTime(2026, 11, 18, 0, 0), endDate = today),
            ),
            today = today,
        )

        assertEquals(listOf("news:n1", "offer:today"), keys(merged))
    }

    @Test
    fun itemsWithoutADateGoLast() {
        val merged = mergeHighlighted(
            news = listOf(news("undated", null), news("n1", LocalDateTime(2020, 1, 1, 0, 0))),
            offers = listOf(offer("o-undated", null)),
            today = today,
        )

        assertEquals(listOf("news:n1", "news:undated", "offer:o-undated"), keys(merged))
    }

    @Test
    fun equalDatesKeepTheirInputOrder() {
        val same = LocalDateTime(2026, 11, 20, 10, 0)
        val merged = mergeHighlighted(
            news = listOf(news("n1", same), news("n2", same)),
            offers = listOf(offer("o1", same)),
            today = today,
        )

        assertEquals(listOf("news:n1", "news:n2", "offer:o1"), keys(merged))
    }

    @Test
    fun nothingStoredGivesAnEmptyList() {
        assertEquals(emptyList(), mergeHighlighted(emptyList(), emptyList(), today))
    }
}
