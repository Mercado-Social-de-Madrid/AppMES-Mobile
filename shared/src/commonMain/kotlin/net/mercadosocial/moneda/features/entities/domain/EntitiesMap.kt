package net.mercadosocial.moneda.features.entities.domain

/** An entity placed on the map (design D4): only entities with usable coordinates become places. */
data class MapPlace(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

/** Where the camera goes when the shown entities change (spec "Camera fitted to the markers"). */
sealed interface CameraTarget {
    /** No places: the camera stays where it is. */
    data object None : CameraTarget

    /** One place, or every place at the same point: centred at street level. */
    data class Point(val latitude: Double, val longitude: Double, val zoom: Double) : CameraTarget

    /** The bounds of every place, fitted with the screen's margin. */
    data class Bounds(val south: Double, val west: Double, val north: Double, val east: Double) : CameraTarget
}

/** Zoom of a single place: street level, not the maximum the legacy `newLatLngBounds` gave (doc 09). */
const val SINGLE_PLACE_ZOOM = 16.0

/**
 * The places of the shown entities, in the list's order. An entity without a latitude or a longitude, or with a
 * NaN or out-of-range one, is left out (the legacy map crashed on a missing coordinate).
 */
fun List<Provider>.mapPlaces(): List<MapPlace> = mapNotNull { provider ->
    val lat = provider.latitude
    val lng = provider.longitude
    if (lat == null || lng == null || lat.isNaN() || lng.isNaN() || lat !in -90.0..90.0 || lng !in -180.0..180.0) {
        null
    } else {
        MapPlace(id = provider.id, name = provider.name, latitude = lat, longitude = lng)
    }
}

/**
 * The camera for [places]. Bounds are the plain minimum and maximum of the coordinates: a node is one region, so
 * places spread across the antimeridian are not handled (they would get bounds around the whole world).
 */
fun cameraTarget(places: List<MapPlace>): CameraTarget {
    if (places.isEmpty()) return CameraTarget.None
    val south = places.minOf { it.latitude }
    val north = places.maxOf { it.latitude }
    val west = places.minOf { it.longitude }
    val east = places.maxOf { it.longitude }
    return if (south == north && west == east) {
        CameraTarget.Point(latitude = south, longitude = west, zoom = SINGLE_PLACE_ZOOM)
    } else {
        CameraTarget.Bounds(south = south, west = west, north = north, east = east)
    }
}

/**
 * Identifies the shown places regardless of their order, so the camera is fitted again only when places are added
 * or removed: not on a recomposition, a reshuffled order or a return from a detail.
 */
fun placesKey(places: List<MapPlace>): Set<String> = places.mapTo(HashSet()) { it.id }

/**
 * The font of the cluster counts: the first bold font stack among the loaded style's symbol layers ([fontStacks], in
 * the style's order, null or empty where a layer has none), else the first one, else null. It must be a font the
 * style's server has: a missing one stops the whole source from rendering (design D5, task 1.3), so with null the
 * counts are not drawn.
 */
fun clusterCountFont(fontStacks: List<List<String>?>): List<String>? {
    val stacks = fontStacks.filterNotNull().filter { it.isNotEmpty() }
    return stacks.firstOrNull { stack -> stack.any { it.contains("Bold", ignoreCase = true) } } ?: stacks.firstOrNull()
}

/**
 * Whether the camera is fitted to the places of [key] (design D6). Not while the entities load: a search's loading
 * empties the list, and counting that as a change would refit the camera when the same results come back. Otherwise
 * only when [key] differs from the last fitted one ([fittedKey], null before the first fit). The key is [placesKey] or
 * its hash, which the screen can save.
 */
fun <K : Any> shouldFitCamera(key: K, fittedKey: K?, loading: Boolean): Boolean = !loading && key != fittedKey

/**
 * The tapped place whose bubble is kept: none once a loaded result no longer has it, so it does not come back with a
 * later result. Kept while the entities load (the list is empty then), so the same results show the bubble again.
 */
fun keptSelection(selectedId: String?, places: List<MapPlace>, loading: Boolean): String? = when {
    selectedId == null || loading -> selectedId
    places.any { it.id == selectedId } -> selectedId
    else -> null
}
