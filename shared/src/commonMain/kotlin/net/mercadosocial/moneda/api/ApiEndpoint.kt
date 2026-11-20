package net.mercadosocial.moneda.api

import io.ktor.http.Url

/** Single place that knows the server URLs. [baseUrl] comes from the instance config and ends with "/". */
class ApiEndpoint(val baseUrl: String) {
    val apiUrl: String get() = "${baseUrl}api/v2/"
    val mediaUrl: String get() = "${baseUrl}media/"
    val host: String get() = Url(baseUrl).host
}

/** Path of a resource scoped to a territorial node, e.g. `nodePath(1, "offers/")` → `nodes/1/offers/`. */
fun nodePath(nodeId: Long, path: String): String = "nodes/$nodeId/$path"
