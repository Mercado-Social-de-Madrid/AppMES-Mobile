package net.mercadosocial.moneda.util

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AppUriHandlerTest {

    @Test
    fun httpAndHttpsAreWebLinks() {
        assertTrue(isWebLink("https://example.org/info"))
        assertTrue(isWebLink("http://example.org"))
        assertTrue(isWebLink("HTTPS://EXAMPLE.ORG"))
    }

    @Test
    fun otherSchemesGoToTheSystem() {
        assertFalse(isWebLink("mailto:info@example.org?subject=Hi"))
        assertFalse(isWebLink("geo:40.4,-3.7"))
    }

    @Test
    fun textWithoutSchemeIsNotAWebLink() {
        assertFalse(isWebLink("example.org"))
        assertFalse(isWebLink("https://"))
        assertFalse(isWebLink(""))
    }

    @Test
    fun mailtoEncodesTheSubject() {
        assertEquals(
            "mailto:info@example.org?subject=Contacto%20desde%20la%20app%20%26%20m%C3%A1s",
            mailtoUri("info@example.org", "Contacto desde la app & más"),
        )
    }
}
