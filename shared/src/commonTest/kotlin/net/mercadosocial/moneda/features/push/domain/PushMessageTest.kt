package net.mercadosocial.moneda.features.push.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The server's payloads (`appMES` `helpers/fcm.py`, `broadcast_notification`): a notification block (title, body)
 * plus the data `event=notification`, `type`, `id` and, for offers, `proveedora`. Data-only sends carry `title` and
 * `message` in the data.
 */
class PushMessageTest {

    private fun data(vararg pairs: Pair<String, Any?>) = mapOf("event" to "notification", *pairs)

    @Test
    fun aNewsPush() {
        val push = parsePush(data("type" to "news", "id" to "96"), title = "Feria de la ESS", body = "El sábado en Matadero")

        assertEquals(
            PushMessage(PushTarget(PushType.News, "96"), "Feria de la ESS", "El sábado en Matadero", entityName = null),
            push,
        )
    }

    @Test
    fun anOfferPushWithItsEntity() {
        val push = parsePush(
            data("type" to "offers", "id" to "42", "proveedora" to "La Panadera"),
            title = "2x1 en pan",
            body = "Solo este mes",
        )

        assertEquals(PushMessage(PushTarget(PushType.Offer, "42"), "2x1 en pan", "Solo este mes", "La Panadera"), push)
    }

    @Test
    fun aBlankEntityIsNoEntity() {
        assertNull(parsePush(data("type" to "offers", "id" to "42", "proveedora" to " "), "t", "b")?.entityName)
    }

    @Test
    fun aDataOnlyPushTakesTheTitleAndMessageFromTheData() {
        val push = parsePush(data("type" to "news", "id" to "1", "title" to "Título", "message" to "Mensaje"), null, null)

        assertEquals("Título", push?.title)
        assertEquals("Mensaje", push?.message)
    }

    @Test
    fun theNotificationTitleWinsOverTheData() {
        val push = parsePush(data("type" to "news", "id" to "1", "title" to "data", "message" to "data"), "notif", "body")

        assertEquals("notif", push?.title)
        assertEquals("body", push?.message)
    }

    @Test
    fun anUnknownTypeIsIgnored() {
        assertNull(parsePush(data("type" to "other", "id" to "1"), "t", "b"))
        assertNull(parsePush(data("id" to "1"), "t", "b"))
    }

    @Test
    fun aMissingOrBlankIdIsIgnored() {
        assertNull(parsePush(data("type" to "news"), "t", "b"))
        assertNull(parsePush(data("type" to "news", "id" to " "), "t", "b"))
        assertNull(parsePush(data("type" to "news", "id" to null), "t", "b"))
    }

    @Test
    fun nonStringValuesAreReadAsText() {
        val push = parsePush(data("type" to "offers", "id" to 42, "proveedora" to true), "t", "b")

        assertEquals(PushTarget(PushType.Offer, "42"), push?.target)
        assertEquals("true", push?.entityName)
    }

    @Test
    fun noTitleOrMessageAnywhereIsNull() {
        val push = parsePush(data("type" to "news", "id" to "1"), title = null, body = "")

        assertNull(push?.title)
        assertNull(push?.message)
    }
}
