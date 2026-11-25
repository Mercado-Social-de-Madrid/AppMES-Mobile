package net.mercadosocial.moneda.features.push.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.channel_news_offers_description
import mes_mobile_app.shared.generated.resources.channel_news_offers_name
import net.mercadosocial.moneda.AppConfig
import net.mercadosocial.moneda.shared.push.PushEventsHolder
import org.jetbrains.compose.resources.getString
import org.junit.After
import org.junit.runner.RunWith
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import java.util.Locale

/** Spec `push-notifications`, "Notification channel": Android's channels exist only on a device (API 26+). */
@RunWith(AndroidJUnit4::class)
class AndroidPushSetupTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val manager = context.getSystemService(NotificationManager::class.java)
    private val setup = AndroidPushSetup(context, KmpNotifierPushService(PushEventsHolder()), AppConfig(isDebug = true))

    /** The texts `start` reads: the device's language (Spanish on the test phone). */
    private val name = runBlocking { getString(Res.string.channel_news_offers_name) }
    private val description = runBlocking { getString(Res.string.channel_news_offers_description) }

    @After
    fun removeChannels() {
        manager.deleteNotificationChannel(AndroidPushSetup.CHANNEL_ID)
        manager.deleteNotificationChannel(AndroidPushSetup.LEGACY_CHANNEL_ID)
        manager.deleteNotificationChannel(AndroidPushSetup.FCM_FALLBACK_CHANNEL_ID)
    }

    @Test
    fun theChannelIsCreatedWithItsTextsAndDefaultImportance() {
        setup.setUpChannels(name, description)

        val channel = assertNotNull(manager.getNotificationChannel(AndroidPushSetup.CHANNEL_ID))
        assertEquals("Noticias y ofertas", channel.name, "the test phone is in Spanish")
        assertEquals("Avisos de nuevas noticias y ofertas del Mercado Social", channel.description)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
    }

    @Test
    fun theLegacyChannelIsDeleted() {
        manager.createNotificationChannel(
            NotificationChannel(AndroidPushSetup.LEGACY_CHANNEL_ID, "Pagos", NotificationManager.IMPORTANCE_HIGH),
        )

        setup.setUpChannels(name, description)

        assertNull(manager.getNotificationChannel(AndroidPushSetup.LEGACY_CHANNEL_ID))
        assertEquals(listOf(AndroidPushSetup.CHANNEL_ID), manager.notificationChannels.map { it.id })
    }

    @Test
    fun fcmsFallbackChannelIsDeleted() {
        manager.createNotificationChannel(
            NotificationChannel(AndroidPushSetup.FCM_FALLBACK_CHANNEL_ID, "Miscellaneous", NotificationManager.IMPORTANCE_DEFAULT),
        )

        setup.setUpChannels(name, description)

        assertNull(manager.getNotificationChannel(AndroidPushSetup.FCM_FALLBACK_CHANNEL_ID))
        assertEquals(listOf(AndroidPushSetup.CHANNEL_ID), manager.notificationChannels.map { it.id })
    }

    @Test
    fun aSecondRunUpdatesTheTextsAndKeepsTheChannel() {
        setup.setUpChannels(name, description)

        setup.setUpChannels("Albisteak eta eskaintzak", "Merkatu Sozialeko albiste eta eskaintza berrien abisuak")

        val channel = assertNotNull(manager.getNotificationChannel(AndroidPushSetup.CHANNEL_ID))
        assertEquals("Albisteak eta eskaintzak", channel.name)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
        assertEquals(1, manager.notificationChannels.size)
    }

    /** `MainActivity` calls it once AppCompat made the in-app language the default locale (below Android 13). */
    @Test
    fun refreshingTheTextsReadsThemInTheDefaultLocale() {
        setup.setUpChannels(name, description)
        val phoneLocale = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("eu"))   // what AppCompat does for an in-app Basque

            runBlocking { setup.refreshChannelTexts() }
        } finally {
            Locale.setDefault(phoneLocale)
        }

        val channel = assertNotNull(manager.getNotificationChannel(AndroidPushSetup.CHANNEL_ID))
        assertEquals("Albisteak eta eskaintzak", channel.name)
        assertEquals("Merkatu Sozialeko albiste eta eskaintza berrien abisuak", channel.description)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
    }
}
