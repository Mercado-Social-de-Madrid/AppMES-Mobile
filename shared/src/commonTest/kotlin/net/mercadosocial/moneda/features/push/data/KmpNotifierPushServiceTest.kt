package net.mercadosocial.moneda.features.push.data

import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.features.push.domain.PushMessage
import net.mercadosocial.moneda.features.push.domain.PushTarget
import net.mercadosocial.moneda.features.push.domain.PushType
import net.mercadosocial.moneda.shared.push.PushEventsHolder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The routing of KMPNotifier's events (design D1, D5, D6); KMPNotifier itself is not initialised on the JVM. */
class KmpNotifierPushServiceTest {

    private val holder = PushEventsHolder()
    private val posted = mutableListOf<Triple<String, String, Map<String, String>>>()
    private val service = KmpNotifierPushService(holder) { title, body, payload -> posted += Triple(title, body, payload) }

    private val offerData = mapOf("event" to "notification", "type" to "offers", "id" to "42", "proveedora" to "La Panadera")
    private val offer = PushMessage(PushTarget(PushType.Offer, "42"), "2x1 en pan", "Solo este mes", "La Panadera")

    @Test
    fun aPushWithTheUiStartedIsADialog() {
        holder.uiStarted = true

        service.onPushReceived("2x1 en pan", "Solo este mes", offerData + ("com.mmk.kmpnotifier.notification.ACTION_NOTIFICATION_CLICK" to "x"))

        assertEquals(offer, holder.foreground.value)
        assertTrue(posted.isEmpty())
    }

    @Test
    fun aDataOnlyPushWithNoUiIsPostedAsANotificationThatCarriesItsData() {
        service.onPushReceived(null, null, offerData + mapOf("title" to "2x1 en pan", "message" to "Solo este mes", "com.mmk.kmpnotifier.notification.ACTION_NOTIFICATION_CLICK" to "x"))

        assertNull(holder.foreground.value)
        val (title, body, payload) = posted.single()
        assertEquals("2x1 en pan", title)
        assertEquals("Solo este mes", body)
        assertEquals(offerData + mapOf("title" to "2x1 en pan", "message" to "Solo este mes"), payload)
    }

    @Test
    fun anAndroidTapIsNotAlsoAReceivedPush() {
        holder.uiStarted = false
        service.onPushReceived(null, null, offerData + mapOf("google.sent_time" to 1L, "google.message_id" to "0:1"))
        holder.uiStarted = true
        service.onPushReceived(null, null, offerData + mapOf("google.sent_time" to 1L))

        assertNull(holder.foreground.value)
        assertTrue(posted.isEmpty())
    }

    @Test
    fun anIosTapOnAColdStartIsNotPostedAgain() {
        service.onPushReceived("2x1 en pan", "Solo este mes", offerData + mapOf("aps" to mapOf("alert" to "…"), "gcm.message_id" to "1"))

        assertTrue(posted.isEmpty())
    }

    @Test
    fun aTapOpensTheItemAndDropsItsPendingDialog() {
        holder.uiStarted = true
        service.onPushReceived("2x1 en pan", "Solo este mes", offerData + ("aps" to "…"))   // iOS reports the tap as a push first

        service.onNotificationTapped(offerData + ("google.message_id" to "0:1"))

        assertEquals(PushTarget(PushType.Offer, "42"), holder.opened.value)
        assertNull(holder.foreground.value)
    }

    @Test
    fun aTapKeepsTheDialogOfAnotherItem() {
        holder.onForeground(offer)

        service.onNotificationTapped(mapOf("type" to "news", "id" to "7"))

        assertEquals(offer, holder.foreground.value)
        assertEquals(PushTarget(PushType.News, "7"), holder.opened.value)
    }

    @Test
    fun anUnreadablePushOrTapIsIgnored() {
        holder.uiStarted = true
        service.onPushReceived("t", "b", mapOf("type" to "other", "id" to "1"))
        service.onNotificationTapped(mapOf("type" to "news"))

        assertNull(holder.foreground.value)
        assertNull(holder.opened.value)
    }

    @Test
    fun consumingIsCompareAndClear() {
        val newer = offer.copy(title = "newer")
        holder.onForeground(offer)
        holder.onForeground(newer)

        holder.consumeForeground(offer)
        assertEquals(newer, holder.foreground.value, "consuming an older push keeps the newer one")
        holder.consumeForeground(newer)
        assertNull(holder.foreground.value)

        holder.onOpened(offer.target)
        holder.consumeOpened(PushTarget(PushType.News, "1"))
        assertEquals(offer.target, holder.opened.value)
        holder.consumeOpened(offer.target)
        assertNull(holder.opened.value)
    }

    @Test
    fun withoutKmpNotifierInitialisedTheCallsFailSoftly() = runTest {
        assertFalse(service.subscribe("mad_news_es"))
        assertFalse(service.unsubscribe("mad_news_es"))
        assertNull(service.token())
    }
}
