package net.mercadosocial.moneda.features.membercheck.domain

import io.ktor.http.URLProtocol
import io.ktor.http.Url

/** A member to check: the node's shortname (`city`) and the member id, as a member card's QR code carries them. */
data class MemberLink(val city: String, val memberId: String)

sealed interface MemberLinkResult {
    data class Valid(val link: MemberLink) : MemberLinkResult
    /** A member card link of this instance without `city` or `member_id`: "El enlace no es válido". */
    data object Invalid : MemberLinkResult
    /** Anything else: another site, another path, plain text. */
    data object NotAMemberLink : MemberLinkResult
}

/**
 * Reads a scanned code or an opened link (design D3; legacy `MemberCheckHelper.parseUrlAndCheck`). A member link is
 * `https` on [publicUrl]'s host with the path `/socia` or `/socia/…` (the legacy App Link `pathPrefix`), so a fork's
 * app only reads its own instance's cards. Not a URL, or not https, is [MemberLinkResult.NotAMemberLink].
 */
fun parseMemberLink(text: String, publicUrl: String): MemberLinkResult {
    val trimmed = text.trim()
    if (!trimmed.startsWith("https://")) return MemberLinkResult.NotAMemberLink
    val url = runCatching { Url(trimmed) }.getOrNull() ?: return MemberLinkResult.NotAMemberLink
    val host = runCatching { Url(publicUrl).host }.getOrNull() ?: return MemberLinkResult.NotAMemberLink
    val isSociaPath = url.encodedPath == "/socia" || url.encodedPath.startsWith("/socia/")
    if (url.protocol != URLProtocol.HTTPS || !url.host.equals(host, ignoreCase = true) || !isSociaPath) {
        return MemberLinkResult.NotAMemberLink
    }
    val city = url.parameters["city"]?.trim().orEmpty()
    val memberId = url.parameters["member_id"]?.trim().orEmpty()
    return if (city.isEmpty() || memberId.isEmpty()) MemberLinkResult.Invalid
    else MemberLinkResult.Valid(MemberLink(city = city, memberId = memberId))
}
