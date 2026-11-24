package net.mercadosocial.moneda.api

import io.ktor.http.Url

/**
 * Single place that knows the server URLs. [baseUrl] (the server the app talks to) and [publicUrl] (the public
 * Mercado Social site) come from the instance config and end with "/".
 */
class ApiEndpoint(val baseUrl: String, val publicUrl: String) {
    init {
        // Fail at startup on a misconfigured instance (an empty template value would otherwise give broken requests
        // or QR codes no scanner accepts). The messages never print the values (InstanceConfig rule).
        require((baseUrl.startsWith("https://") || baseUrl.startsWith("http://")) && baseUrl.endsWith("/") && baseUrl.length > "http://".length + 1) {
            "InstanceConfig.BASE_URL must be an http(s) URL ending with \"/\""
        }
        // A site root: member card codes are `<site>/socia/…`, which the App Link filter and the parser expect.
        require(publicUrl.startsWith("https://") && publicUrl.endsWith("/") && publicUrl.length > "https://".length + 1 &&
            publicUrl.removePrefix("https://").removeSuffix("/").none { it == '/' }) {
            "InstanceConfig.PUBLIC_URL must be an https site root ending with \"/\", with no path (App Links need https)"
        }
    }

    val apiUrl: String get() = "${baseUrl}api/v2/"
    val mediaUrl: String get() = "${baseUrl}media/"
    val host: String get() = Url(baseUrl).host

    /**
     * What a member card's QR code encodes (legacy `MemberCheckHelper.createQrUrl`): on the public site whatever
     * [baseUrl] is, and not URL-encoded, as the legacy `String.format` (member check, U12, parses it).
     */
    fun memberCardUrl(city: String, memberId: String): String = "${publicUrl}socia/?city=$city&member_id=$memberId"
}

/** Path of a resource scoped to a territorial node, e.g. `nodePath(1, "offers/")` → `nodes/1/offers/`. */
fun nodePath(nodeId: Long, path: String): String = "nodes/$nodeId/$path"
