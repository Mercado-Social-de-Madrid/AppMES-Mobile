package net.mercadosocial.moneda.features.offers.domain

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** An offer of the selected node (legacy `Offer`), current or not: [isCurrent] decides where it is listed. */
data class Offer(
    val id: String,
    /** Null for a few live offers; [displayTitle] falls back to the entity's name. */
    val title: String?,
    val descriptionHtml: String?,
    val bannerUrl: String?,
    val providerId: String?,
    val providerName: String?,
    val discountPercent: Double?,
    val discountedPrice: Double?,
    val endDate: LocalDate?,
    val publishedAt: LocalDateTime?,
    val active: Boolean,
) {
    /** Spec `offers` / `highlighted`: an offer without a title shows its entity's name. */
    val displayTitle: String get() = title ?: providerName.orEmpty()

    fun isCurrent(today: LocalDate): Boolean = isCurrentOffer(active, endDate, today)

    /** `10%`, or null without a discount percentage. */
    val discountPercentText: String? get() = formatDiscountPercent(discountPercent)

    /** `12,50 €`, or null without a discounted price. */
    val discountedPriceText: String? get() = formatPrice(discountedPrice)
}
