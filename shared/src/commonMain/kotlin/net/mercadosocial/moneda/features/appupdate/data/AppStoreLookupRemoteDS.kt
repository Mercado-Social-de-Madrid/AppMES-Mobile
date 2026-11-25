package net.mercadosocial.moneda.features.appupdate.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.ContentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.safeRequest

/**
 * Apple's public App Store lookup (design D6), used by the iOS update checker. Its URL is Apple's, not an instance
 * URL, so it is a versioned constant. It talks through [createAppStoreHttpClient], never the MES API client.
 */
class AppStoreLookupRemoteDS(private val client: HttpClient) {

    companion object {
        const val LOOKUP_URL = "https://itunes.apple.com/lookup"
    }

    /** The app with [bundleId] in the store of [country] (ISO 3166 alpha-2, lowercase); Apple's default store when null. */
    suspend fun lookup(bundleId: String, country: String?): ApiResult<AppStoreLookupResponse> =
        safeRequest {
            client.get(LOOKUP_URL) {
                parameter("bundleId", bundleId)
                if (country != null) parameter("country", country)
            }
        }
}

/**
 * A plain client for the App Store lookup: none of the MES API client's plugins (base URL, session, language,
 * retries; inventory §7.6.5). Apple answers `text/javascript`, so JSON is read from that type too. The [engine] is
 * the app's engine single; Ktor does not close an engine it was handed.
 */
fun createAppStoreHttpClient(engine: HttpClientEngine, json: Json): HttpClient = HttpClient(engine) {
    install(ContentNegotiation) {
        json(json)
        json(json, contentType = ContentType("text", "javascript"))
    }
}

@Serializable
data class AppStoreLookupResponse(
    @SerialName("results") val results: List<AppStoreAppResponse> = emptyList(),
)

@Serializable
data class AppStoreAppResponse(
    @SerialName("version") val version: String? = null,
    @SerialName("trackViewUrl") val trackViewUrl: String? = null,
    @SerialName("minimumOsVersion") val minimumOsVersion: String? = null,
)
