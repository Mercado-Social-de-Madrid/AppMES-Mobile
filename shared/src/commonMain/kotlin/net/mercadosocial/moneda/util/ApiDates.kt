package net.mercadosocial.moneda.util

import co.touchlab.kermit.Logger
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime

/** Parses the API's `published_date` (ISO local date-time, e.g. `2026-11-19T11:55:32.057658`). */
fun parseApiDate(raw: String): LocalDateTime? = try {
    LocalDateTime.parse(raw)
} catch (e: IllegalArgumentException) {
    null
}

/** Parses an API date without time (`yyyy-MM-dd`, offer end dates); an unreadable one is null and logged. */
fun parseApiLocalDate(raw: String): LocalDate? = try {
    LocalDate.parse(raw)
} catch (e: IllegalArgumentException) {
    Logger.w(e) { "Unreadable API date: $raw" }
    null
}

/** `dd/MM/yyyy`, as the legacy app shows dates. */
fun formatDate(date: LocalDateTime): String = formatDate(date.date)

/** `dd/MM/yyyy` for a date without time (offer end dates). */
fun formatDate(date: LocalDate): String {
    val day = date.day.toString().padStart(2, '0')
    val month = date.month.ordinal.plus(1).toString().padStart(2, '0')
    return "$day/$month/${date.year}"
}
