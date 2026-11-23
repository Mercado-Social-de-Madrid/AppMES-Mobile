package net.mercadosocial.moneda.api

import com.russhwolf.settings.MapSettings
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.AppConfig
import net.mercadosocial.moneda.features.nodes.data.ContentLanguageProvider
import net.mercadosocial.moneda.features.nodes.data.NodeCacheDS
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.testutil.FakeLanguageProvider
import net.mercadosocial.moneda.testutil.FakeSecureStorage
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.testApiEndpoint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HttpClientFactoryTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val requests = mutableListOf<HttpRequestData>()
    private val secureStorage = FakeSecureStorage()
    private val sessionHolder = SessionHolder(secureStorage)
    private val languageProvider = FakeLanguageProvider("eu")
    private val nodeCacheDS = NodeCacheDS(MapSettings(), json)

    private fun client(respond: MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { respond("[]") }) =
        createHttpClient(
            engine = MockEngine { request -> requests += request; respond(request) },
            json = json,
            apiEndpoint = testApiEndpoint,
            sessionHolder = sessionHolder,
            contentLanguage = ContentLanguageProvider(nodeCacheDS, languageProvider),
            appConfig = AppConfig(isDebug = false),
        )

    @Test
    fun relativePathsResolveAgainstTheApiUrl() = runTest {
        client().get("nodes/2/news/")

        assertEquals("${TEST_BASE_URL}api/v2/nodes/2/news/", requests.single().url.toString())
    }

    @Test
    fun acceptLanguageIsTheContentLanguage() = runTest {
        nodeCacheDS.setSelectedNode(Node(id = 2, name = "Madrid", shortname = "mad", enabledLangs = listOf("es")))

        client().get("nodes/2/news/")

        assertEquals("es", requests.single().headers[HttpHeaders.AcceptLanguage])
    }

    @Test
    fun tokenIsSentToTheApiHostOnly() = runTest {
        sessionHolder.setAuthToken("abc123")
        val client = client()

        client.get("consumer/")
        client.get("https://fediverse.example/api/v1/timelines/public")

        assertEquals("Token abc123", requests[0].headers[HttpHeaders.Authorization])
        assertNull(requests[1].headers[HttpHeaders.Authorization])
    }

    @Test
    fun unauthorizedWithTokenExpiresTheSession() = runTest {
        sessionHolder.setAuthToken("abc123")

        client { respond("", HttpStatusCode.Unauthorized) }.get("consumer/")

        assertTrue(sessionHolder.sessionExpired.value)
        assertNull(sessionHolder.authToken.value)
        assertNull(secureStorage.getString(SessionHolder.AUTH_TOKEN))
    }

    @Test
    fun unauthorizedWithoutTokenDoesNotExpireAnything() = runTest {
        client { respond("", HttpStatusCode.Unauthorized) }.get("login/")

        assertFalse(sessionHolder.sessionExpired.value)
    }

    @Test
    fun storedTokenIsAvailableFromTheFirstRequest() = runTest {
        secureStorage.putString(SessionHolder.AUTH_TOKEN, "stored")
        val holder = SessionHolder(secureStorage)

        assertEquals("stored", holder.authToken.value)
    }
}
