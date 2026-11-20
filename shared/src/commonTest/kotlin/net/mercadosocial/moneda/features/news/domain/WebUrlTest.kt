package net.mercadosocial.moneda.features.news.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Values taken from the live news of the Madrid node (more_info_url). */
class WebUrlTest {

    @Test
    fun webUrlsWithSchemeAreKept() {
        assertEquals("https://form.jotform.com/262663089030355", toWebUrlOrNull("https://form.jotform.com/262663089030355"))
        assertEquals("http://madridess.reasmadrid.org/la-economia/", toWebUrlOrNull("http://madridess.reasmadrid.org/la-economia/"))
    }

    @Test
    fun webAddressesWithoutSchemeGetHttps() {
        assertEquals("https://elarenero.org", toWebUrlOrNull("elarenero.org"))
        assertEquals("https://www.carnecruda.es", toWebUrlOrNull("www.carnecruda.es"))
        assertEquals(
            "https://framaforms.org/encuesta-para-la-planificacion",
            toWebUrlOrNull(" framaforms.org/encuesta-para-la-planificacion "),
        )
    }

    @Test
    fun valuesThatAreNotWebAddressesAreRejected() {
        assertNull(toWebUrlOrNull(""))
        assertNull(toWebUrlOrNull(null))
        assertNull(toWebUrlOrNull("coordinacion@mercadosocial.madrid"))
        assertNull(toWebUrlOrNull("Enlace: https://bit.ly/2GFwC14"))
        assertNull(toWebUrlOrNull("mailto:hola@mercadosocial.madrid"))
        assertNull(toWebUrlOrNull("localhost"))
    }
}
