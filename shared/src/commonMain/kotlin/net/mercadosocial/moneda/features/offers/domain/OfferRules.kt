package net.mercadosocial.moneda.features.offers.domain

import kotlinx.datetime.LocalDate
import kotlin.math.roundToLong

/**
 * Spec `offers`, "Current offers": active, and ending today or later or never. Shared by the entity detail and
 * the Highlighted list, so they cannot drift.
 */
fun isCurrentOffer(active: Boolean, endDate: LocalDate?, today: LocalDate): Boolean =
    active && (endDate == null || endDate >= today)

/** `10%`, `7,69%`, `12,5%`; null when there is no discount (0 or missing). Comma decimals in es and eu. */
fun formatDiscountPercent(percent: Double?): String? {
    if (percent == null || percent <= 0.0) return null
    val hundredths = (percent * 100).roundToLong()
    val whole = hundredths / 100
    val decimals = (hundredths % 100).toString().padStart(2, '0').trimEnd('0')
    return if (decimals.isEmpty()) "$whole%" else "$whole,$decimals%"
}

/** `12,50 €`; null when there is no discounted price (0 or missing). */
fun formatPrice(price: Double?): String? {
    if (price == null || price <= 0.0) return null
    val cents = (price * 100).roundToLong()
    return "${cents / 100},${(cents % 100).toString().padStart(2, '0')} €"
}
