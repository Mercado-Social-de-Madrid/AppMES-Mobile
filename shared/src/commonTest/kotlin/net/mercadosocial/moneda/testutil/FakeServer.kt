package net.mercadosocial.moneda.testutil

import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import net.mercadosocial.moneda.fixtures.CATEGORIES_JSON
import net.mercadosocial.moneda.fixtures.NEWS_JSON
import net.mercadosocial.moneda.fixtures.ENTITY_PROFILE_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_PERSON_JSON
import net.mercadosocial.moneda.fixtures.NODES_JSON
import net.mercadosocial.moneda.fixtures.PERSON_PROFILE_JSON
import net.mercadosocial.moneda.fixtures.OFFERS_JSON
import net.mercadosocial.moneda.fixtures.PROVIDERS_JSON
import net.mercadosocial.moneda.fixtures.PROVIDERS_SEARCH_JSON

/** The live-API fixtures by path: what a full sync (and a search, with query parameters) receives. */
fun MockRequestHandleScope.respondFixture(request: HttpRequestData): HttpResponseData {
    val path = request.url.encodedPath
    return when {
        path.endsWith("/nodes/") -> respondJson(NODES_JSON)
        path.endsWith("/news/") -> respondJson(NEWS_JSON)
        path.endsWith("/categories/") -> respondJson(CATEGORIES_JSON)
        path.endsWith("/offers/") -> respondJson(OFFERS_JSON)
        path.endsWith("/login/") -> respondJson(LOGIN_PERSON_JSON)
        path.endsWith("/consumer/") -> respondJson(PERSON_PROFILE_JSON)
        path.endsWith("/provider/") -> respondJson(ENTITY_PROFILE_JSON)
        path.endsWith("/providers/") && request.url.parameters.isEmpty() -> respondJson(PROVIDERS_JSON)
        path.endsWith("/providers/") -> respondJson(PROVIDERS_SEARCH_JSON)
        else -> error("No fixture for $path")
    }
}
