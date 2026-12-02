package net.mercadosocial.moneda.features.appupdate.data

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.appupdate.domain.AppStoreRelease
import net.mercadosocial.moneda.fixtures.APP_STORE_LOOKUP_EMPTY_JSON
import net.mercadosocial.moneda.fixtures.APP_STORE_LOOKUP_JSON
import net.mercadosocial.moneda.fixtures.APP_STORE_LOOKUP_MINIMUM_OS
import net.mercadosocial.moneda.fixtures.APP_STORE_LOOKUP_URL
import net.mercadosocial.moneda.fixtures.APP_STORE_LOOKUP_VERSION
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/** The App Store lookup (design D6) over the plain client, with Apple's `text/javascript` answers. */
class AppStoreLookupRemoteDSTest {

    private val requests = mutableListOf<HttpRequestData>()

    private fun remoteDS(body: String, status: HttpStatusCode = HttpStatusCode.OK) = AppStoreLookupRemoteDS(
        createAppStoreHttpClient(
            engine = MockEngine { request ->
                requests += request
                respond(body, status, headersOf(HttpHeaders.ContentType, "text/javascript; charset=utf-8"))
            },
            json = testJson,
        ),
    )

    @Test
    fun readsARealLookupAnswer() = runTest {
        val result = remoteDS(APP_STORE_LOOKUP_JSON).lookup(bundleId = "org.example.app", country = "es")

        val response = assertIs<ApiResult.Success<AppStoreLookupResponse>>(result).data
        assertEquals(
            AppStoreRelease(
                version = APP_STORE_LOOKUP_VERSION,
                storeUrl = APP_STORE_LOOKUP_URL,
                minimumOsVersion = APP_STORE_LOOKUP_MINIMUM_OS,
            ),
            response.toDomainRelease(),
        )
        val url = requests.single().url
        assertEquals("itunes.apple.com", url.host)
        assertEquals("/lookup", url.encodedPath)
        assertEquals("org.example.app", url.parameters["bundleId"])
        assertEquals("es", url.parameters["country"])
    }

    @Test
    fun withoutACountryTheParameterIsLeftOut() = runTest {
        remoteDS(APP_STORE_LOOKUP_EMPTY_JSON).lookup(bundleId = "org.example.app", country = null)

        assertNull(requests.single().url.parameters["country"])
    }

    @Test
    fun anAppNotInTheStoreHasNoRelease() = runTest {
        val result = remoteDS(APP_STORE_LOOKUP_EMPTY_JSON).lookup(bundleId = "org.example.app", country = "es")

        assertNull(assertIs<ApiResult.Success<AppStoreLookupResponse>>(result).data.toDomainRelease())
    }

    @Test
    fun aResultWithoutAVersionOrStorePageHasNoRelease() {
        assertNull(AppStoreLookupResponse(listOf(AppStoreAppResponse(version = null, trackViewUrl = "https://x"))).toDomainRelease())
        assertNull(AppStoreLookupResponse(listOf(AppStoreAppResponse(version = "2.0", trackViewUrl = ""))).toDomainRelease())
    }

    @Test
    fun aServerErrorIsAnError() = runTest {
        val result = remoteDS("", HttpStatusCode.InternalServerError).lookup(bundleId = "org.example.app", country = "es")

        assertEquals(500, assertIs<ApiResult.Error>(result).code)
    }

    @Test
    fun aMalformedBodyIsUnexpected() = runTest {
        val result = remoteDS("<html>maintenance</html>").lookup(bundleId = "org.example.app", country = "es")

        assertIs<ApiResult.UnexpectedError>(result)
    }
}
