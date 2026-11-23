package net.mercadosocial.moneda.testutil

import com.russhwolf.settings.MapSettings
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.AppConfig
import net.mercadosocial.moneda.api.ApiEndpoint
import net.mercadosocial.moneda.api.SessionHolder
import net.mercadosocial.moneda.api.createHttpClient
import net.mercadosocial.moneda.features.nodes.data.ContentLanguageProvider
import net.mercadosocial.moneda.features.nodes.data.NodeCacheDS

/** Same Json configuration as `dataModule`. */
val testJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

/** Host of the tests' fake server. Tests build every URL from these constants, never from a literal host. */
const val TEST_HOST = "mercadosocial.app"
const val TEST_BASE_URL = "https://$TEST_HOST/"
/** The public site (member card QR codes): the same host, as in production. */
const val TEST_PUBLIC_URL = "https://$TEST_HOST/"

val testApiEndpoint = ApiEndpoint(baseUrl = TEST_BASE_URL, publicUrl = TEST_PUBLIC_URL)

fun MockRequestHandleScope.respondJson(body: String, status: HttpStatusCode = HttpStatusCode.OK): HttpResponseData =
    respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

/** Shared storage and the real HttpClient over a MockEngine, as wired in production. */
class TestEnvironment(
    handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = { respondJson("[]") },
) {
    val requests = mutableListOf<HttpRequestData>()
    val settings = MapSettings()
    val nodeCacheDS = NodeCacheDS(settings, testJson)
    val languageProvider = FakeLanguageProvider("es")
    val contentLanguage = ContentLanguageProvider(nodeCacheDS, languageProvider)
    val sessionHolder = SessionHolder(FakeSecureStorage())

    var handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData = handler

    val client: HttpClient = createHttpClient(
        engine = MockEngine { request -> requests += request; this@TestEnvironment.handler(this, request) },
        json = testJson,
        apiEndpoint = testApiEndpoint,
        sessionHolder = sessionHolder,
        contentLanguage = contentLanguage,
        appConfig = AppConfig(isDebug = false),
    )
}
