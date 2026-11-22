package net.mercadosocial.moneda.util

private val schemeRegex = Regex("^https?://\\S+$", RegexOption.IGNORE_CASE)
private val hostWithPathRegex = Regex("^[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+(:\\d+)?(/\\S*)?$")

/**
 * Returns an openable web URL for [raw], mirroring the legacy `WebUtils.isValidLink` rule (news more-info links,
 * entity websites and benefit links): `http(s)` URLs are
 * kept, a bare web address (`elarenero.org`) gets `https://`, and anything else (empty, email, free text,
 * other schemes) is rejected.
 */
fun toWebUrlOrNull(raw: String?): String? {
    val value = raw?.trim().orEmpty()
    return when {
        value.isEmpty() -> null
        schemeRegex.matches(value) -> value
        hostWithPathRegex.matches(value) -> "https://$value"
        else -> null
    }
}
