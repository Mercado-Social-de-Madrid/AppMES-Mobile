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

    @Test
    fun mailtoWithABody() {
        assertEquals(
            "mailto:info@example.org?subject=Solicitar%20baja%20y%20eliminar%20cuenta&body=N%C3%BAmero%20de%20socia:%201234",
            mailtoUri("info@example.org", "Solicitar baja y eliminar cuenta", "Número de socia: 1234"),
        )
    }

    @Test
    fun mailtoWithoutAnAddress() {
        assertEquals("mailto:?subject=Baja%20eskatu%20eta%20kontua%20ezabatu", mailtoUri(null, "Baja eskatu eta kontua ezabatu"))
    }

    @Test
    fun mailtoKeepsReservedCharactersEncodedInTheBody() {
        assertEquals("mailto:a@example.org?subject=x&body=a%26b%3Dc%3Fd%23e", mailtoUri("a@example.org", "x", "a&b=c?d#e"))
    }
}
