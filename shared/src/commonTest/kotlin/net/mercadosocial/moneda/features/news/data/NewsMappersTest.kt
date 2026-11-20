package net.mercadosocial.moneda.features.news.data

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.builtins.ListSerializer
import net.mercadosocial.moneda.fixtures.NEWS_JSON
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NewsMappersTest {

    private val responses = testJson.decodeFromString(ListSerializer(NewsResponse.serializer()), NEWS_JSON)
    private fun domain(id: String) =
        responses.first { it.id == id }.toDbNews().toDomainNews(mediaUrl = testApiEndpoint.mediaUrl)

    @Test
    fun liveFixtureParses() {
        assertEquals(listOf("95", "4", "96", "53", "81", "2", "19"), responses.map { it.id })
    }

    @Test
    fun relativeBannerIsResolvedAgainstTheMediaUrl() {
        assertEquals(
            "${TEST_BASE_URL}media/news/9c7e5e2f-2ec6-45f4-a232-278474a1130c.jpg",
            domain("96").bannerUrl,
        )
    }

    @Test
    fun emptyBannerMeansNoImage() {
        assertNull(domain("53").bannerUrl)
    }

    @Test
    fun absoluteBannerIsKept() {
        val entity = responses.first().toDbNews().copy(bannerImage = "https://cdn.example/a.jpg")
        assertEquals("https://cdn.example/a.jpg", entity.toDomainNews(testApiEndpoint.mediaUrl).bannerUrl)
    }

    @Test
    fun htmlShortDescriptionBecomesPlainText() {
        val text = domain("2").shortDescription
        assertTrue(text.startsWith("Os esperamos el próximo sábado 1 de junio"), text)
        assertFalse(text.contains('<') || text.contains("&oacute;"), text)
        assertEquals(text.trim(), text)
    }

    @Test
    fun publishedDateIsParsedWithMicroseconds() {
        val date = assertNotNullDate(domain("96").publishedDate)
        assertEquals(LocalDateTime(2026, 11, 19, 11, 55, 32, 57_658_000), date)
        assertEquals("19/11/2026", domain("96").publishedDateText)
    }

    @Test
    fun emptyMoreInfoUrlAndNullTextAreKept() {
        val news = domain("95")
        assertNull(news.moreInfoText)
        assertNull(news.moreInfoWebUrl)
    }

    private fun assertNotNullDate(date: LocalDateTime?): LocalDateTime = requireNotNull(date) { "date not parsed" }
}
