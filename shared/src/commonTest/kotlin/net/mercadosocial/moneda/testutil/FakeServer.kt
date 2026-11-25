package net.mercadosocial.moneda.testutil

import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
        NEWS_ITEM.matches(path) -> respondItem(NEWS_JSON, path)
        OFFER_ITEM.matches(path) -> respondItem(OFFERS_JSON, path)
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

private val NEWS_ITEM = Regex(".*/nodes/\\d+/news/[^/]+/")
private val OFFER_ITEM = Regex(".*/nodes/\\d+/offers/[^/]+/")

/** A detail retrieve (`…/news/{id}/`): the list fixture's item with that id, or the server's 404. */
private fun MockRequestHandleScope.respondItem(listJson: String, path: String): HttpResponseData {
    val id = path.trimEnd('/').substringAfterLast('/')
    val item = Json.parseToJsonElement(listJson).jsonArray.firstOrNull { it.jsonObject["id"]?.jsonPrimitive?.content == id }
    return if (item != null) respondJson(item.toString())
    else respondJson("""{"detail": "No encontrado."}""", HttpStatusCode.NotFound)
}
