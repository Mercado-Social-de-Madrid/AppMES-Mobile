package net.mercadosocial.moneda.api

import co.touchlab.kermit.Logger
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpRequestRetry
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import net.mercadosocial.moneda.AppConfig
import net.mercadosocial.moneda.features.nodes.data.ContentLanguageProvider
import io.ktor.client.plugins.logging.Logger as KtorLogger

fun createHttpClient(
    engine: HttpClientEngine,
    json: Json,
    apiEndpoint: ApiEndpoint,
    sessionHolder: SessionHolder,
    contentLanguage: ContentLanguageProvider,
    appConfig: AppConfig,
): HttpClient = HttpClient(engine) {
    expectSuccess = false                                   // status codes are handled by safeRequest

    defaultRequest { url(apiEndpoint.apiUrl) }

    install(ContentNegotiation) { json(json) }

    install(HttpTimeout) {
        connectTimeoutMillis = 15_000
        requestTimeoutMillis = 30_000
    }

    install(HttpRequestRetry) {                             // only idempotent requests are retried
        retryIf(maxRetries = 2) { request, response ->
            request.method == HttpMethod.Get && response.status.value in 500..599
        }
        retryOnExceptionIf(maxRetries = 2) { request, cause ->
            request.method == HttpMethod.Get && cause !is CancellationException
        }
        exponentialDelay()
    }

    install(Logging) {
        logger = object : KtorLogger {
            override fun log(message: String) = Logger.withTag("Http").d { message }
        }
        level = if (appConfig.isDebug) LogLevel.INFO else LogLevel.NONE
        sanitizeHeader { it == HttpHeaders.Authorization }
    }

    install(createClientPlugin("SessionHeaders") {
        onRequest { request, _ ->
            request.header(HttpHeaders.AcceptLanguage, contentLanguage.current())
            // Only our API gets the token; absolute URLs to other servers (Fediverse) never do.
            if (request.url.host == apiEndpoint.host) {
                sessionHolder.authToken.value?.let { request.header(HttpHeaders.Authorization, "Token $it") }
            }
        }
        onResponse { response ->
            // A 401 on an authenticated request means the session is no longer valid (no refresh tokens).
            if (response.status == HttpStatusCode.Unauthorized &&
                response.call.request.headers[HttpHeaders.Authorization] != null
            ) {
                sessionHolder.onSessionExpired()
            }
        }
    })
}
