package net.mercadosocial.moneda.features.push.data

import com.russhwolf.settings.MapSettings
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PushTopicsLocalDSTest {

    private val settings = MapSettings()
    private val localDS = PushTopicsLocalDS(settings, Json)

    @Test
    fun nothingStoredMeansNoTopicsAndNoCleanup() {
        assertTrue(localDS.getSubscribedTopics().isEmpty())
        assertFalse(localDS.isCleanupDone())
    }

    @Test
    fun theTopicsAndTheCleanupFlagRoundTrip() {
        localDS.setSubscribedTopics(setOf("mad_news_es", "mad_offers_es"))
        localDS.setCleanupDone()

        val reread = PushTopicsLocalDS(settings, Json)
        assertEquals(setOf("mad_news_es", "mad_offers_es"), reread.getSubscribedTopics())
        assertTrue(reread.isCleanupDone())
        localDS.setSubscribedTopics(emptySet())
        assertTrue(reread.getSubscribedTopics().isEmpty())
    }

    @Test
    fun anUnreadableValueIsNoTopics() {
        settings.putString(PushTopicsLocalDS.SUBSCRIBED_TOPICS, "not json")

        assertTrue(localDS.getSubscribedTopics().isEmpty())
    }
}
