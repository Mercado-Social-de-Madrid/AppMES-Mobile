package net.mercadosocial.moneda.util

import androidx.compose.runtime.Composable
import co.touchlab.kermit.Logger
import io.ktor.http.encodeURLParameter
import androidx.compose.ui.platform.UriHandler

/**
 * The app's [UriHandler], provided as `LocalUriHandler` in `App()`: web links (`http`, `https`) open in an
 * in-app browser (Custom Tabs on Android, `SFSafariViewController` on iOS); other links (`mailto:`…) go to
 * the system. Like Compose's default handler, `openUri` throws [IllegalArgumentException] when nothing can
 * open the link.
 */
@Composable
expect fun rememberAppUriHandler(): UriHandler

/** True for links the in-app browser opens. */
fun isWebLink(uri: String): Boolean {
    val scheme = uri.substringBefore(':', missingDelimiterValue = "").lowercase()
    return (scheme == "http" || scheme == "https") && uri.length > scheme.length + 3
}

/** Opens [uri] and returns false, instead of throwing, when no app can open it (the caller shows a message). */
fun UriHandler.tryOpenUri(uri: String): Boolean = try {
    openUri(uri)
    true
} catch (e: IllegalArgumentException) {
    Logger.w(e) { "Could not open $uri" }
    false
}

/**
 * A `mailto:` link to [address] (none: the mail app asks for it) with an encoded [subject] and, when given, [body]:
 * spaces as `%20`, as mail apps expect, and `:` kept readable (RFC 6068 allows it in a header value).
 */
fun mailtoUri(address: String?, subject: String, body: String? = null): String = buildString {
    append("mailto:").append(address.orEmpty())
    append("?subject=").append(subject.encodeMailtoValue())
    if (body != null) append("&body=").append(body.encodeMailtoValue())
}

private fun String.encodeMailtoValue(): String = encodeURLParameter().replace("%3A", ":")
