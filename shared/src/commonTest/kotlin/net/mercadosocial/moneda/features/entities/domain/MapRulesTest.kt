package net.mercadosocial.moneda.features.entities.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The map's pure rules (design D4, spec `entities-map` "Map contents" and "Camera fitted to the markers"). */
class MapRulesTest {

    private fun provider(id: String, lat: Double?, lng: Double?) =
        Provider(id = id, name = "Entity $id", latitude = lat, longitude = lng)

    // --- mapPlaces ---

    @Test
    fun placesKeepTheListOrder() {
        val places = listOf(provider("b", 40.0, -3.0), provider("a", 41.0, -1.0), provider("c", 40.5, -2.0)).mapPlaces()
        assertEquals(listOf("b", "a", "c"), places.map { it.id })
        assertEquals(MapPlace(id = "b", name = "Entity b", latitude = 40.0, longitude = -3.0), places.first())
    }

    @Test
    fun entitiesWithoutUsableCoordinatesAreSkipped() {
        val places = listOf(
            provider("nullLat", null, -3.0),
            provider("nullLng", 40.0, null),
            provider("nanLat", Double.NaN, -3.0),
            provider("nanLng", 40.0, Double.NaN),
            provider("lat91", 91.0, -3.0),
            provider("latMinus91", -91.0, -3.0),
            provider("lng181", 40.0, 181.0),
            provider("lngMinus181", 40.0, -181.0),
            provider("ok", 40.0, -3.0),
            provider("edges", 90.0, -180.0),
        ).mapPlaces()
        assertEquals(listOf("ok", "edges"), places.map { it.id })
    }

    // --- cameraTarget ---

    @Test
    fun noPlacesKeepsTheCamera() {
        assertEquals(CameraTarget.None, cameraTarget(emptyList()))
    }

    @Test
    fun onePlaceIsCentredAtStreetLevel() {
        val places = listOf(provider("a", 40.4168, -3.7038)).mapPlaces()
        assertEquals(CameraTarget.Point(latitude = 40.4168, longitude = -3.7038, zoom = 16.0), cameraTarget(places))
    }

    @Test
    fun placesAtOnePointAreCentredAtStreetLevel() {
        val places = listOf(provider("a", 40.4168, -3.7038), provider("b", 40.4168, -3.7038)).mapPlaces()
        assertEquals(CameraTarget.Point(latitude = 40.4168, longitude = -3.7038, zoom = 16.0), cameraTarget(places))
    }

    @Test
    fun severalPlacesAreFittedToTheirBounds() {
        val places = listOf(
            provider("a", 40.4168, -3.7038),
            provider("b", 41.6488, -0.8891),
            provider("c", 39.4699, -0.3763),
        ).mapPlaces()
        assertEquals(
            CameraTarget.Bounds(south = 39.4699, west = -3.7038, north = 41.6488, east = -0.3763),
            cameraTarget(places),
        )
    }

    @Test
    fun twoPlacesOnOneMeridianAreBounds() {
        val places = listOf(provider("a", 40.0, -3.0), provider("b", 41.0, -3.0)).mapPlaces()
        assertEquals(CameraTarget.Bounds(south = 40.0, west = -3.0, north = 41.0, east = -3.0), cameraTarget(places))
    }

    // --- placesKey ---

    @Test
    fun placesKeyIgnoresTheOrder() {
        val one = listOf(provider("a", 40.0, -3.0), provider("b", 41.0, -1.0)).mapPlaces()
        assertEquals(placesKey(one), placesKey(one.reversed()))
    }

    @Test
    fun placesKeyChangesWhenAnIdIsAddedOrRemoved() {
        val two = listOf(provider("a", 40.0, -3.0), provider("b", 41.0, -1.0)).mapPlaces()
        val three = two + listOf(provider("c", 39.0, -2.0)).mapPlaces()
        assertNotEquals(placesKey(two), placesKey(three))
        assertNotEquals(placesKey(two), placesKey(two.take(1)))
    }

    // --- clusterCountFont (design D5: a font the tile server lacks stops the whole source from rendering) ---

    @Test
    fun countFontIsTheStylesFirstBoldFont() {
        val fonts = listOf(null, listOf("Noto Sans Italic"), listOf("Noto Sans Regular"), listOf("Noto Sans Bold"))
        assertEquals(listOf("Noto Sans Bold"), clusterCountFont(fonts))
    }

    @Test
    fun countFontFallsBackToTheStylesFirstFont() {
        assertEquals(listOf("Noto Sans Regular"), clusterCountFont(listOf(emptyList(), listOf("Noto Sans Regular"), listOf("Noto Sans Italic"))))
    }

    @Test
    fun noCountFontWhenTheStyleHasNone() {
        assertNull(clusterCountFont(listOf(null, emptyList())))
        assertNull(clusterCountFont(emptyList()))
    }

    // --- shouldFitCamera (design D6) ---

    @Test
    fun theFirstPlacesAreFitted() {
        assertTrue(shouldFitCamera(key = setOf("a"), fittedKey = null, loading = false))
    }

    @Test
    fun theSamePlacesAreNotFittedAgain() {
        assertFalse(shouldFitCamera(key = setOf("a", "b"), fittedKey = setOf("b", "a"), loading = false))
    }

    @Test
    fun otherPlacesAreFitted() {
        assertTrue(shouldFitCamera(key = setOf("a", "c"), fittedKey = setOf("a", "b"), loading = false))
        assertTrue(shouldFitCamera(key = emptySet(), fittedKey = setOf("a"), loading = false))
    }

    @Test
    fun nothingIsFittedWhileLoading() {
        assertFalse(shouldFitCamera(key = emptySet(), fittedKey = setOf("a"), loading = true))
        assertFalse(shouldFitCamera(key = setOf("a"), fittedKey = null, loading = true))
    }

    // --- keptSelection ---

    @Test
    fun theSelectionIsKeptWhileItsPlaceIsShown() {
        val places = listOf(provider("a", 40.0, -3.0), provider("b", 41.0, -1.0)).mapPlaces()
        assertEquals("b", keptSelection("b", places, loading = false))
    }

    @Test
    fun theSelectionIsDroppedWhenALoadedResultHasNotItsPlace() {
        val places = listOf(provider("a", 40.0, -3.0)).mapPlaces()
        assertNull(keptSelection("b", places, loading = false))
        assertNull(keptSelection("b", emptyList(), loading = false))
    }

    @Test
    fun theSelectionIsKeptWhileLoading() {
        assertEquals("b", keptSelection("b", emptyList(), loading = true))
    }

    @Test
    fun noSelectionStaysNone() {
        assertNull(keptSelection(null, listOf(provider("a", 40.0, -3.0)).mapPlaces(), loading = false))
    }
}
