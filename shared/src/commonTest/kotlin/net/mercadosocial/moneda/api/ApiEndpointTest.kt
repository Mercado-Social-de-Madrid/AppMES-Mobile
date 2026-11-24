package net.mercadosocial.moneda.api

import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.TEST_HOST
import net.mercadosocial.moneda.testutil.TEST_PUBLIC_URL
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ApiEndpointTest {

    private val endpoint = ApiEndpoint(baseUrl = TEST_BASE_URL, publicUrl = TEST_PUBLIC_URL)

    @Test
    fun urlsAreDerivedFromTheBaseUrl() {
        assertEquals("${TEST_BASE_URL}api/v2/", endpoint.apiUrl)
        assertEquals("${TEST_BASE_URL}media/", endpoint.mediaUrl)
        assertEquals(TEST_HOST, endpoint.host)
    }

    /** Spec `member-card`, "Member QR code": the legacy `URL_QR_MEMBER_CARD` + `?city=%s&member_id=%s`. */
    @Test
    fun memberCardUrlIsOnThePublicSite() {
        assertEquals("https://$TEST_HOST/socia/?city=mad&member_id=1234", endpoint.memberCardUrl("mad", "1234"))
    }

    @Test
    fun memberCardUrlIgnoresTheServerTheAppTalksTo() {
        val againstTestServer = ApiEndpoint(baseUrl = "https://test.example.org/", publicUrl = TEST_PUBLIC_URL)
        assertEquals("https://$TEST_HOST/socia/?city=mad&member_id=1234", againstTestServer.memberCardUrl("mad", "1234"))
    }

    @Test
    fun nodePathScopesAResourceToANode() {
        assertEquals("nodes/2/news/", nodePath(2, "news/"))
    }

    // --- Instance configuration guard ---

    @Test
    fun emptyOrMalformedBaseUrlIsRejected() {
        listOf("", "/", "https://", "https://example.org", "ftp://example.org/").forEach { bad ->
            val error = assertFailsWith<IllegalArgumentException>(bad) { ApiEndpoint(baseUrl = bad, publicUrl = TEST_PUBLIC_URL) }
            assertTrue("BASE_URL" in error.message.orEmpty())
        }
    }

    @Test
    fun emptyOrMalformedPublicUrlIsRejected() {
        // A path would make the instance's own card codes unreadable by its scanner and App Links (U12 review).
        listOf("", "/", "https://", "https://example.org", "http://example.org/", "https://example.org/app/").forEach { bad ->
            val error = assertFailsWith<IllegalArgumentException>(bad) { ApiEndpoint(baseUrl = TEST_BASE_URL, publicUrl = bad) }
            assertTrue("PUBLIC_URL" in error.message.orEmpty())
            assertFalse(bad.isNotEmpty() && bad != "/" && bad in error.message.orEmpty())      // the value is not printed
        }
    }

    @Test
    fun localHttpServerIsAcceptedAsBaseUrl() {
        ApiEndpoint(baseUrl = "http://10.0.2.2:8000/", publicUrl = TEST_PUBLIC_URL)
    }
}
