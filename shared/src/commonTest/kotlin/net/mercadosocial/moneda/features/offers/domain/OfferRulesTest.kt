package net.mercadosocial.moneda.features.offers.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Spec `offers`, "Current offers" and "Offer discount". */
class OfferRulesTest {

    private val today = LocalDate(2026, 11, 22)

    @Test
    fun activeOfferEndingTomorrowOrTodayIsCurrent() {
        assertTrue(isCurrentOffer(active = true, endDate = LocalDate(2026, 11, 23), today = today))
        assertTrue(isCurrentOffer(active = true, endDate = today, today = today))
    }

    @Test
    fun expiredOfferIsNotCurrent() {
        assertFalse(isCurrentOffer(active = true, endDate = LocalDate(2026, 11, 21), today = today))
    }

    @Test
    fun inactiveOfferIsNeverCurrent() {
        assertFalse(isCurrentOffer(active = false, endDate = LocalDate(2099, 1, 1), today = today))
        assertFalse(isCurrentOffer(active = false, endDate = null, today = today))
    }

    @Test
    fun activeOfferWithoutEndDateIsCurrent() {
        assertTrue(isCurrentOffer(active = true, endDate = null, today = today))
    }

    @Test
    fun discountPercentKeepsUpToTwoDecimalsWithAComma() {
        assertEquals("10%", formatDiscountPercent(10.0))
        assertEquals("7,69%", formatDiscountPercent(7.69))
        assertEquals("12,5%", formatDiscountPercent(12.5))
        assertEquals("100%", formatDiscountPercent(100.0))
    }

    @Test
    fun zeroOrMissingPercentIsNoDiscount() {
        assertNull(formatDiscountPercent(0.0))
        assertNull(formatDiscountPercent(null))
    }

    @Test
    fun priceHasTwoDecimalsAndTheEuroSign() {
        assertEquals("12,50 €", formatPrice(12.5))
        assertEquals("90,00 €", formatPrice(90.0))
        assertEquals("1234,56 €", formatPrice(1234.56))       // no thousands separator
        assertEquals("0,99 €", formatPrice(0.99))
    }

    @Test
    fun zeroOrMissingPriceIsNone() {
        assertNull(formatPrice(0.0))
        assertNull(formatPrice(null))
    }
}
