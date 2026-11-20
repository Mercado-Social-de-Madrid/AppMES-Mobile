package net.mercadosocial.moneda.features.news.domain

import kotlinx.datetime.LocalDateTime

/** Parses the API's `published_date` (ISO local date-time, e.g. `2026-11-19T11:55:32.057658`). */
fun parseApiDate(raw: String): LocalDateTime? = try {
    LocalDateTime.parse(raw)
} catch (e: IllegalArgumentException) {
    null
}

/** `dd/MM/yyyy`, as the legacy app shows dates. */
fun formatDate(date: LocalDateTime): String {
    val day = date.day.toString().padStart(2, '0')
    val month = date.month.ordinal.plus(1).toString().padStart(2, '0')
    return "$day/$month/${date.year}"
}

private val schemeRegex = Regex("^https?://\\S+$", RegexOption.IGNORE_CASE)
private val hostWithPathRegex = Regex("^[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+(:\\d+)?(/\\S*)?$")

/**
 * Returns an openable web URL for [raw], mirroring the legacy `WebUtils.isValidLink` rule: `http(s)` URLs are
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
