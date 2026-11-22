package net.mercadosocial.moneda.util

import io.ktor.http.encodeURLParameter

/*
 * Links that open a location in a maps app (inventory 7.2). Coordinates use Kotlin's `Double.toString()`, which
 * always writes a `.` decimal separator whatever the device locale. Labels are percent-encoded (spaces as `%20`).
 */

/** Android: every maps app that handles `geo:` is offered. `(` and `)` delimit the label, so they are removed. */
fun geoUri(latitude: Double, longitude: Double, label: String): String {
    val point = "$latitude,$longitude"
    val safeLabel = label.replace("(", "").replace(")", "").replace(Regex("\\s+"), " ").trim()
    return "geo:$point?q=$point(${safeLabel.encodeURLParameter()})"
}

/** The fallback when no maps app is installed, opened in the in-app browser. */
fun openStreetMapUrl(latitude: Double, longitude: Double): String =
    "https://www.openstreetmap.org/?mlat=$latitude&mlon=$longitude#map=17/$latitude/$longitude"

fun appleMapsUrl(latitude: Double, longitude: Double, label: String): String =
    "https://maps.apple.com/?ll=$latitude,$longitude&q=${label.encodeURLParameter()}"

/** Organic Maps' URL scheme (`om://map`, API version 1). */
fun organicMapsUrl(latitude: Double, longitude: Double, label: String): String =
    "om://map?v=1&ll=$latitude,$longitude&n=${label.encodeURLParameter()}"

fun osmAndUrl(latitude: Double, longitude: Double, label: String): String =
    "osmandmaps://?lat=$latitude&lon=$longitude&z=17&title=${label.encodeURLParameter()}"

/** Google Maps' iOS URL scheme; it takes no label. */
fun googleMapsAppUrl(latitude: Double, longitude: Double): String =
    "comgooglemaps://?q=$latitude,$longitude&center=$latitude,$longitude"
