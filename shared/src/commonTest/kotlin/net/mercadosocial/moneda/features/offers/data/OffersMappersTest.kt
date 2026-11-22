package net.mercadosocial.moneda.features.offers.data

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import net.mercadosocial.moneda.features.offers.domain.Offer
import net.mercadosocial.moneda.fixtures.OFFERS_JSON
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Characterization of the legacy `Offer` model on live data (fixture cases listed in `OffersFixture.kt`). */
class OffersMappersTest {

    private val response = testJson.decodeFromString<List<OfferResponse>>(OFFERS_JSON)
    private val mediaUrl = testApiEndpoint.mediaUrl
    private val offers = response.map { it.toDbOffer().toDomainOffer(mediaUrl) }
    private val today = LocalDate(2026, 11, 22)
    private fun offer(provider: String): Offer = offers.first { it.providerName!!.startsWith(provider) }

    @Test
    fun fixtureParses() {
        assertEquals(7, response.size)
    }

    @Test
    fun bannerIsAbsoluteAndAnEmptyOneIsNull() {
        assertTrue(offer("Jabones Mami").bannerUrl!!.startsWith(mediaUrl + "offers/"))
        assertNull(offer("Ocio Alternativo").bannerUrl)                         // "" in the API
    }

    @Test
    fun providerIsKeptOnTheOffer() {
        val offer = offer("Jabones Mami")
        assertEquals("3a08c7ee-4e24-4574-94fc-7253909975ea", offer.providerId)
        assertEquals("Jabones Mami", offer.providerName)
    }

    @Test
    fun datesAreParsed() {
        val offer = offer("Jabones Mami")
        assertEquals(LocalDate(2027, 11, 20), offer.endDate)
        assertEquals(LocalDateTime(2026, 11, 20, 10, 9, 51, 750_503_000), offer.publishedAt)
        assertNull(offer("Ocio Alternativo").endDate)                           // null in the API
    }

    @Test
    fun unreadableEndDateCountsAsNone() {
        val raw = OfferResponse(id = "x", active = true, endDate = "31/12/2099")
        val offer = raw.toDbOffer().toDomainOffer(mediaUrl)
        assertNull(offer.endDate)
        assertTrue(offer.isCurrent(today))
    }

    @Test
    fun missingTitleFallsBackToTheEntityName() {
        val offer = offer("KUADERNOtaller")
        assertNull(offer.title)
        assertEquals("KUADERNOtaller", offer.displayTitle)
        assertEquals("Descubre la cosmética natural de JABONES MAMI", offer("Jabones Mami").displayTitle)
    }

    @Test
    fun descriptionIsKeptAsHtml() {
        assertTrue(offer("Jabones Mami").descriptionHtml!!.startsWith("<p>"))
        assertNull(OfferResponse(id = "x", description = " ").toDbOffer().toDomainOffer(mediaUrl).descriptionHtml)
    }

    @Test
    fun discounts() {
        offer("Jabones Mami").let { assertEquals("10%", it.discountPercentText); assertNull(it.discountedPriceText) }      // 10.0, 0.0
        offer("Corio").let { assertEquals("10%", it.discountPercentText); assertEquals("63,00 €", it.discountedPriceText) }
        offer("La Bezindalla").let { assertEquals("5%", it.discountPercentText); assertNull(it.discountedPriceText) }      // 5.0, null
        offer("Títeres").let { assertNull(it.discountPercentText); assertEquals("17,00 €", it.discountedPriceText) }       // null, 17.0
        offer("Ocio Alternativo").let { assertNull(it.discountPercentText); assertNull(it.discountedPriceText) }          // 0.0, 0.0
    }

    @Test
    fun currentOffersOfTheFixture() {
        val current = offers.filter { it.isCurrent(today) }.map { it.providerName }
        assertEquals(listOf("Jabones Mami", "Corio Psicología", "Ocio Alternativo y Sostenible Medinat Mayrit", "KUADERNOtaller"), current)
        assertFalse(offer("Títeres").isCurrent(today))                          // inactive
        assertFalse(offer("La Bezindalla").isCurrent(today))                    // ended 2026-06-09
    }

    @Test
    fun missingActiveCountsAsActive() {
        assertTrue(OfferResponse(id = "x").toDbOffer().active)
    }
}
