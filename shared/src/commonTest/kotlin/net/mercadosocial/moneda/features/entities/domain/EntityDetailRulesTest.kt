package net.mercadosocial.moneda.features.entities.domain

import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Characterization of the legacy detail rules (`EntityInfoActivity.setupInfoButtons`,
 * `EntityInfoPresenter.onBenefitLinkClick`, `Benefit`) plus the U4 decisions (inventory 7.1, current offers).
 */
class EntityDetailRulesTest {

    @Test
    fun httpWebsiteIsKept() {
        assertEquals("https://proyectocrudo.com/", websiteUrl("https://proyectocrudo.com/"))
        assertEquals("http://www.biolibere.es", websiteUrl(" http://www.biolibere.es "))
    }

    @Test
    fun bareDomainGetsHttps() {
        assertEquals("https://www.agenciacontentos.com", websiteUrl("www.agenciacontentos.com"))
        assertEquals("https://example.org/a/b", websiteUrl("example.org/a/b"))
    }

    @Test
    fun doubledSchemeIsCollapsed() {
        assertEquals("https://reasaragon.net/", websiteUrl("http://https://reasaragon.net/"))     // live Aragón data
    }

    @Test
    fun blankOrJunkWebsiteIsHidden() {
        assertNull(websiteUrl(null))
        assertNull(websiteUrl("   "))
        assertNull(websiteUrl("no tenemos web"))
        assertNull(websiteUrl("localhost"))
        assertNull(websiteUrl("info@example.org"))
    }

    @Test
    fun emailIsValidated() {
        assertEquals("info@biolibere.es", validEmail(" info@biolibere.es "))
        assertEquals("info@biolibere.es", validEmail("mailto:info@biolibere.es"))
        assertNull(validEmail("info@"))
        assertNull(validEmail("info biolibere.es"))
        assertNull(validEmail(""))
        assertNull(validEmail(null))
    }

    @Test
    fun firstOfSeveralPhoneNumbersIsDialled() {
        assertEquals("999999999", dialNumber("999999999  /   9"))                   // live Madrid data
        assertEquals("645618759", dialNumber("645 61 87 59 / 607 94 08"))           // live Aragón data
        assertEquals("910000000", dialNumber("910000000, 610000000"))
    }

    @Test
    fun internationalPrefixIsKept() {
        assertEquals("+34910000000", dialNumber("+34 910 000 000"))
    }

    @Test
    fun tooShortPhoneIsHidden() {
        assertNull(dialNumber("12"))
        assertNull(dialNumber(""))
        assertNull(dialNumber(null))
    }

    @Test
    fun benefitLinkIsClassified() {
        assertEquals(BenefitLink.Email("shop@example.org"), classifyBenefitLink(" shop@example.org "))
        assertEquals(
            BenefitLink.Web("https://www.aseguradossolidarios.com/seguros-viaje/"),
            classifyBenefitLink("https://www.aseguradossolidarios.com/seguros-viaje/"),
        )
        assertEquals(BenefitLink.Web("https://shop.example.org"), classifyBenefitLink("shop.example.org"))
        assertEquals(BenefitLink.Invalid, classifyBenefitLink("Pregunta en tienda"))
        assertEquals(BenefitLink.Invalid, classifyBenefitLink("call us"))
    }

    private val today = LocalDate(2026, 11, 21)
    private fun offer(id: String, end: LocalDate?, active: Boolean = true) = ProviderOffer(id, "Offer $id", null, end, active)

    @Test
    fun currentOffersKeepActiveOnesNotEnded() {
        val offers = listOf(
            offer("today", today),
            offer("yesterday", LocalDate(2026, 11, 20)),
            offer("inactive", LocalDate(2099, 12, 31), active = false),
            offer("noEnd", null),
            offer("future", LocalDate(2099, 12, 31)),
        )
        assertEquals(listOf("today", "noEnd", "future"), currentOffers(offers, today).map { it.id })  // API order kept
    }

    @Test
    fun identicalBenefitTextsAreShownOnce() {
        assertEquals(BenefitTexts("<p>10%</p>", null), benefitTexts("<p>10%</p>", "<p>10%</p>"))
        assertEquals(BenefitTexts("<p>10%</p>", null), benefitTexts("<p>10%</p>", "  <p>10%</p>\n"))
    }

    @Test
    fun differentBenefitTextsAreBothShown() {
        assertEquals(BenefitTexts("<p>10%</p>", "<p>20%</p>"), benefitTexts("<p>10%</p>", "<p>20%</p>"))
    }

    @Test
    fun blankBenefitTextsAreDropped() {
        assertEquals(BenefitTexts("<p>7%</p>", null), benefitTexts("<p>7%</p>", ""))
        assertEquals(BenefitTexts(null, "<p>20%</p>"), benefitTexts("  ", "<p>20%</p>"))
    }

    @Test
    fun visitorLosesTheLinksAndTheCodeOnly() {
        val full = BenefitInfo.Active(
            texts = BenefitTexts("<p>10%</p>", "<p>20%</p>"),
            inPerson = false,
            online = true,
            includesIntercoopMembers = false,
            discountCode = "PROMOVIAJES",
            linkText = "Solicitar descuento",
            membersLink = "https://shop.example.org",
            entitiesLink = "shop@example.org",
        )
        assertEquals(full.copy(membersLink = null, entitiesLink = null, discountCode = null), full.forVisitor())
    }

    @Test
    fun visitorSeesNoneAndNotLoadedUnchanged() {
        assertEquals(BenefitInfo.None, BenefitInfo.None.forVisitor())
        assertEquals(BenefitInfo.NotLoaded, BenefitInfo.NotLoaded.forVisitor())
    }

    @Test
    fun locationNeedsBothNonZeroCoordinates() {
        assertEquals(GeoPoint(40.4669, -3.7240), geoPoint(40.4669, -3.7240))
        assertNull(geoPoint(null, -3.7240))
        assertNull(geoPoint(40.4669, null))
        assertNull(geoPoint(0.0, -3.7240))      // legacy: `latitude != 0 && longitude != 0`
    }
}
