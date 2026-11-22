package net.mercadosocial.moneda.features.highlighted.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import net.mercadosocial.moneda.features.news.domain.News
import net.mercadosocial.moneda.features.offers.domain.Offer

/** One row of the Highlighted list (legacy `Novelty`): a news item or an offer. */
sealed interface HighlightedItem {
    val key: String
    val publishedAt: LocalDateTime?

    data class NewsItem(val news: News) : HighlightedItem {
        override val key: String get() = "news:${news.id}"
        override val publishedAt: LocalDateTime? get() = news.publishedDate
    }

    data class OfferItem(val offer: Offer) : HighlightedItem {
        override val key: String get() = "offer:${offer.id}"
        override val publishedAt: LocalDateTime? get() = offer.publishedAt
    }
}

/**
 * Spec `highlighted`, "Highlighted list" (legacy `NoveltiesPresenter`): the news and the current offers, newest
 * first by published date. Items without a readable date go last; the sort is stable, so items with the same date
 * keep their input order (news before offers, each in API order).
 */
fun mergeHighlighted(news: List<News>, offers: List<Offer>, today: LocalDate): List<HighlightedItem> =
    (news.map { HighlightedItem.NewsItem(it) } + offers.filter { it.isCurrent(today) }.map { HighlightedItem.OfferItem(it) })
        .sortedWith(compareByDescending(nullsFirst()) { it.publishedAt })
