package net.mercadosocial.moneda.features.entities.data

import kotlinx.datetime.LocalDate
import net.mercadosocial.moneda.features.entities.domain.BenefitInfo
import net.mercadosocial.moneda.features.entities.domain.BenefitTexts
import net.mercadosocial.moneda.features.entities.domain.GeoPoint
import net.mercadosocial.moneda.features.entities.domain.ProviderDetail
import net.mercadosocial.moneda.fixtures.PROVIDER_DETAILS_JSON
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Characterization of the legacy detail data (`Entity`, `Benefit`, `Offer`, `SocialProfile`) on live data. */
class ProviderDetailsMappersTest {

    private val response = testJson.decodeFromString<List<ProviderResponse>>(PROVIDER_DETAILS_JSON)
    private val mediaUrl = testApiEndpoint.mediaUrl
    private fun detail(name: String): ProviderDetail =
        response.toDbProviders().first { it.name.startsWith(name) }.toDomainProviderDetail(categories = emptyList(), mediaUrl = mediaUrl)
    private fun activeBenefit(name: String) = assertIs<BenefitInfo.Active>(detail(name).benefit)

    @Test
    fun fixtureParses() {
        assertEquals(6, response.size)
    }

    @Test
    fun photosAreAbsoluteInApiOrder() {
        val photos = detail("Crudo").photoUrls
        assertEquals(3, photos.size)
        assertTrue(photos.all { it.startsWith(mediaUrl + "photos/") })
        assertTrue(photos.first().startsWith(mediaUrl + "photos/3f71814"))
    }

    @Test
    fun entityWithoutGalleryPhotosHasNoPhotos() {
        assertEquals(emptyList(), detail("Agencia Contentos").photoUrls)     // the screen shows the default banner
    }

    @Test
    fun logoIsTheAbsoluteProfileImage() {
        assertTrue(detail("Crudo").logoUrl!!.startsWith(mediaUrl + "entities/"))
    }

    @Test
    fun blankTextsAreNull() {
        val detail = detail("ASEGURADOS")
        assertNull(detail.shortDescription)          // "" in the API
        assertNull(detail.servicesHtml)              // "" in the API
        assertTrue(detail.descriptionHtml!!.startsWith("<p>"))
    }

    @Test
    fun htmlTextsAreKeptAsHtml() {
        assertTrue(detail("Crudo").servicesHtml!!.contains("Serigraf&iacute;a"))
    }

    @Test
    fun contactFieldsAreValidated() {
        val contentos = detail("Agencia Contentos")
        assertEquals("https://www.agenciacontentos.com", contentos.website)
        assertEquals("hola@agenciacontentos.com", contentos.email)
        assertEquals("656352171", contentos.phone)
        assertEquals("645618759", detail("2+DOS").phone)                     // "645 61 87 59 / 607 94 08"
        assertEquals("https://reasaragon.net/", detail("REAS").website)       // "http://https://reasaragon.net/"
        assertNull(detail("Crudo").phone)
    }

    @Test
    fun locationComesFromTheCoordinates() {
        val location = detail("Crudo").location
        assertIs<GeoPoint>(location)
        assertEquals(40.3915469207847, location.latitude)
    }

    @Test
    fun socialProfileLogosAreAbsolute() {
        val profiles = detail("Crudo").socialProfiles
        assertEquals("Facebook", profiles.first().name)
        assertTrue(profiles.all { it.logoUrl!!.startsWith(mediaUrl + "logos_redes_sociales/") })
    }

    @Test
    fun balanceUrlIsKept() {
        assertEquals("${TEST_BASE_URL}1/balance/00099", detail("2+DOS").balanceUrl)
        assertNull(detail("Crudo").balanceUrl)
    }

    @Test
    fun identicalBenefitTextsAreShownOnceAndSameLinksOnce() {
        val benefit = activeBenefit("Crudo")
        assertNull(benefit.texts.forEntitiesHtml)
        assertEquals("crudosostenible@gmail.com", benefit.membersLink)
        assertNull(benefit.entitiesLink)                                      // the same address: one button
        assertEquals("Solicitar descuento", benefit.linkText)
        assertEquals(false, benefit.inPerson)
        assertEquals(true, benefit.online)
    }

    @Test
    fun differentBenefitTextsAndLinks() {
        val benefit = activeBenefit("ASEGURADOS")
        assertEquals(BenefitTexts("<p>10% descuento en seguros de viaje</p>", benefit.texts.forEntitiesHtml), benefit.texts)
        assertTrue(benefit.texts.forEntitiesHtml!!.contains("20% de descuento"))
        assertEquals("PROMOVIAJES", benefit.discountCode)
        assertEquals("https://www.aseguradossolidarios.com/seguros-viaje/", benefit.membersLink)
        assertEquals("seguros@example.org", benefit.entitiesLink)
        assertTrue(benefit.includesIntercoopMembers)
    }

    @Test
    fun benefitNotForIntercoopMembers() {
        val benefit = activeBenefit("Biolibere")
        assertEquals(false, benefit.includesIntercoopMembers)
        assertNull(benefit.texts.forEntitiesHtml)                              // blank in the API
        assertNull(benefit.discountCode)                                       // blank in the API
    }

    @Test
    fun entityWithoutBenefit() {
        assertEquals(BenefitInfo.None, detail("REAS").benefit)
    }

    @Test
    fun inactiveBenefitIsNone() {
        val entity = ProviderResponse(id = "x", name = "X", benefit = BenefitResponse(active = false, benefitForMembers = "10%"))
        assertEquals(BenefitInfo.None, entity.toDbProvider().toDomainProviderDetail(emptyList(), mediaUrl).benefit)
    }

    @Test
    fun offersKeepApiOrderWithParsedDatesAndImages() {
        val offers = detail("Crudo").offers
        assertEquals(4, offers.size)
        assertNull(offers[0].endDate)                                          // "Ropa ecológica", no end date
        assertNull(offers[0].imageUrl)                                         // banner_image null
        assertEquals(LocalDate(2024, 7, 31), offers[1].endDate)
        assertTrue(offers[1].imageUrl!!.startsWith(mediaUrl + "offers/"))
        assertEquals(false, offers[3].active)                                  // edited inactive offer
    }

    @Test
    fun unreadableOfferDateCountsAsNone() {
        val entity = ProviderResponse(id = "x", name = "X", offers = listOf(OfferResponse(id = "o", active = true, title = "T", endDate = "31/12/2099")))
        assertNull(entity.toDbProvider().toDomainProviderDetail(emptyList(), mediaUrl).offers.single().endDate)
    }

    @Test
    fun rowStoredByVersion2ShowsOnlyListFields() {
        val row = response.toDbProviders().first { it.name == "Crudo" }.copy(details = null)
        val detail = row.toDomainProviderDetail(emptyList(), mediaUrl)
        assertEquals(BenefitInfo.NotLoaded, detail.benefit)
        assertEquals(false, detail.detailsLoaded)
        assertEquals(listOf(mediaUrl + row.coverImage), detail.photoUrls)   // the cover as the only photo
        assertNull(detail.descriptionHtml)
        assertEquals(emptyList(), detail.offers)
        assertIs<GeoPoint>(detail.location)
    }

    @Test
    fun personalFieldsAreNotStored() {
        val json = testJson.encodeToString(ProviderDetails.serializer(), response.first().toProviderDetails())
        listOf("cif", "member_id", "owner", "legal_form").forEach { assertTrue(it !in json, it) }
    }
}
