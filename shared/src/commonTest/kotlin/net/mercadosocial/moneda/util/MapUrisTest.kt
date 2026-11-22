package net.mercadosocial.moneda.util

import kotlin.test.Test
import kotlin.test.assertEquals

/** "Open in maps" links (inventory 7.2), with live Madrid coordinates. */
class MapUrisTest {

    private val lat = 40.4669149958051
    private val lng = -3.72404336929321

    @Test
    fun geoUriWithEncodedLabel() {
        assertEquals(
            "geo:40.4669149958051,-3.72404336929321?q=40.4669149958051,-3.72404336929321(3%20Letras%20PAN)",
            geoUri(lat, lng, "3 Letras PAN"),
        )
    }

    @Test
    fun parenthesesAreRemovedFromTheGeoLabel() {
        // `(` and `)` delimit the label in a geo URI, so they cannot appear inside it.
        assertEquals("geo:1.5,2.5?q=1.5,2.5(Coop%20Madrid%20S.Coop)", geoUri(1.5, 2.5, "Coop (Madrid) S.Coop"))
    }

    @Test
    fun accentsAndAmpersandsAreEncoded() {
        assertEquals("geo:1.5,2.5?q=1.5,2.5(Asociaci%C3%B3n%20A%26B)", geoUri(1.5, 2.5, "Asociación A&B"))
    }

    @Test
    fun openStreetMap() {
        assertEquals(
            "https://www.openstreetmap.org/?mlat=40.4669149958051&mlon=-3.72404336929321#map=17/40.4669149958051/-3.72404336929321",
            openStreetMapUrl(lat, lng),
        )
    }

    @Test
    fun appleMaps() {
        assertEquals("https://maps.apple.com/?ll=40.4669149958051,-3.72404336929321&q=3%20Letras%20PAN", appleMapsUrl(lat, lng, "3 Letras PAN"))
    }

    @Test
    fun organicMaps() {
        assertEquals("om://map?v=1&ll=40.4669149958051,-3.72404336929321&n=3%20Letras%20PAN", organicMapsUrl(lat, lng, "3 Letras PAN"))
    }

    @Test
    fun osmAnd() {
        assertEquals(
            "osmandmaps://?lat=40.4669149958051&lon=-3.72404336929321&z=17&title=3%20Letras%20PAN",
            osmAndUrl(lat, lng, "3 Letras PAN"),
        )
    }

    @Test
    fun googleMapsApp() {
        assertEquals(
            "comgooglemaps://?q=40.4669149958051,-3.72404336929321&center=40.4669149958051,-3.72404336929321",
            googleMapsAppUrl(lat, lng),
        )
    }

    @Test
    fun wholeCoordinatesKeepADecimalPoint() {
        assertEquals("https://www.openstreetmap.org/?mlat=41.0&mlon=-1.0#map=17/41.0/-1.0", openStreetMapUrl(41.0, -1.0))
    }
}
