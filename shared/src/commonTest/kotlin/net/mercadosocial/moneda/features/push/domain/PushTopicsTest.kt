package net.mercadosocial.moneda.features.push.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Characterization of the legacy `App.updateFirebaseTopicsNode/Lang` names against the server's `helpers/fcm.py`. */
class PushTopicsTest {

    @Test
    fun theNodesTwoTopicsInTheContentLanguage() {
        assertEquals(setOf("mad_news_es", "mad_offers_es"), pushTopics("mad", "es"))
        assertEquals(setOf("nav_news_eu", "nav_offers_eu"), pushTopics("nav", "eu"))
    }

    @Test
    fun anUpperCaseShortnameIsLowercasedAsTheServerDoes() {
        assertEquals(setOf("mad_news_es", "mad_offers_es"), pushTopics("MAD", "es"))
    }

    @Test
    fun noNodeMeansNoTopics() {
        assertTrue(pushTopics(null, "es").isEmpty())
        assertTrue(pushTopics(" ", "es").isEmpty())
        assertTrue(cleanupTopics(null, "es").isEmpty())
    }

    @Test
    fun theCleanupDropsThePreMultilanguageTopicsAndTheOtherLanguages() {
        assertEquals(setOf("mad_news", "mad_offers", "mad_news_eu", "mad_offers_eu"), cleanupTopics("mad", "es"))
        assertEquals(setOf("eus_news", "eus_offers", "eus_news_es", "eus_offers_es"), cleanupTopics("EUS", "eu"))
    }
}
