package net.mercadosocial.moneda.features.nodes.data

import kotlinx.serialization.builtins.ListSerializer
import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.features.nodes.domain.SocialProfile
import net.mercadosocial.moneda.fixtures.NODES_JSON
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NodesMappersTest {

    private val responses = testJson.decodeFromString(ListSerializer(NodeResponse.serializer()), NODES_JSON)
    private fun node(shortname: String) =
        responses.first { it.shortname == shortname }.toDomainNode(mediaUrl = testApiEndpoint.mediaUrl)

    @Test
    fun menuFieldsAreMapped() {
        val madrid = node("mad")

        assertEquals("https://www.mercadosocial.madrid/", madrid.webpageLink)
        assertEquals("${TEST_BASE_URL}2/info", madrid.infoPageUrl)
        assertEquals("comunicacion@mercadosocial.madrid", madrid.contactEmail)
        assertTrue(madrid.selfRegisterAllowed)
        assertTrue(madrid.memberCardEnabled)
        assertEquals(5, madrid.socialProfiles.size)
    }

    @Test
    fun nodeWithoutMemberCardOrSelfRegistration() {
        val navarra = node("nav")

        assertFalse(navarra.memberCardEnabled)
        assertFalse(navarra.selfRegisterAllowed)
    }

    @Test
    fun missingOptionalFieldsAreAbsent() {
        val murcia = node("mur")

        assertNull(murcia.webpageLink)
        assertEquals(emptyList(), murcia.socialProfiles)
    }

    @Test
    fun blankStringsMeanAbsent() {
        val hidden = node("hid")

        assertNull(hidden.contactEmail)
        assertNull(hidden.infoPageUrl)
    }

    @Test
    fun relativeLogoIsResolvedAgainstTheMediaUrl() {
        val youtube = node("mad").socialProfiles.first { it.name == "Youtube" }

        assertEquals("${TEST_BASE_URL}media/logos_redes_sociales/youtube.png", youtube.logoUrl)
        assertEquals("https://www.youtube.com/channel/UCWfYyNJGH-ruUqrsWbYa4Jw", youtube.url)
    }

    @Test
    fun absoluteLogoIsKeptAndProfilesWithoutUrlAreDropped() {
        val response = NodeResponse(
            id = 2, name = "Madrid", shortname = "mad",
            socialProfiles = listOf(
                SocialProfileResponse(name = "Web", url = "https://example.org", logo = "https://cdn.example/web.png"),
                SocialProfileResponse(name = "Empty", url = " ", logo = "logos/empty.png"),
                SocialProfileResponse(name = "No logo", url = "https://example.org/b", logo = ""),
            ),
        )

        assertEquals(
            listOf(
                SocialProfile(name = "Web", url = "https://example.org", logoUrl = "https://cdn.example/web.png"),
                SocialProfile(name = "No logo", url = "https://example.org/b", logoUrl = null),
            ),
            response.toDomainNode(testApiEndpoint.mediaUrl).socialProfiles,
        )
    }

    @Test
    fun memberCardIsEnabledWhenTheFieldIsMissing() {
        val response = testJson.decodeFromString(NodeResponse.serializer(), """{"id":2,"name":"Madrid","shortname":"mad"}""")

        val node = response.toDomainNode(testApiEndpoint.mediaUrl)

        assertTrue(node.memberCardEnabled)
        assertFalse(node.selfRegisterAllowed)
    }

    @Test
    fun aNodeStoredBeforeTheMenuFieldsStillDecodes() {
        // Shape stored by NodeCacheDS in Phase 0b.
        val stored = """{"id":3,"name":"Navarra","shortname":"nav","enabledLangs":["es","eu"]}"""

        val node = testJson.decodeFromString(Node.serializer(), stored)

        assertEquals(Node(id = 3, name = "Navarra", shortname = "nav", enabledLangs = listOf("es", "eu")), node)
        assertTrue(node.memberCardEnabled)
        assertNull(node.infoPageUrl)
    }

    @Test
    fun balanceBadgeIsResolvedAgainstTheMediaUrl() {
        assertEquals(testApiEndpoint.mediaUrl + "badge/21231595-e0e6-43f6-b109-b4e812e3da44.png", node("ara").balanceBadgeUrl)
    }

    @Test
    fun aNodeStoredBeforeTheBadgeStillDecodes() {
        // Shape stored by NodeCacheDS in U1.
        val stored = """{"id":2,"name":"Madrid","shortname":"mad","enabledLangs":["es"],"memberCardEnabled":true,"socialProfiles":[]}"""

        assertNull(testJson.decodeFromString(Node.serializer(), stored).balanceBadgeUrl)
    }

    @Test
    fun registrationLinksAreMappedAndBlankOnesAreAbsent() {
        val madrid = node("mad")
        assertEquals(true, madrid.registerConsumerUrl?.startsWith("http"))
        assertEquals(true, madrid.registerProviderUrl?.startsWith("http"))
        val navarra = node("nav")
        assertEquals("${TEST_BASE_URL}consumer_register/nav?from_app", navarra.registerConsumerUrl)
        assertNull(navarra.registerProviderUrl)                                 // "" in the API
    }

    @Test
    fun aNodeStoredBeforeTheRegistrationLinksStillDecodes() {
        val stored = """{"id":2,"name":"Madrid","shortname":"mad","enabledLangs":["es"],"memberCardEnabled":true,"socialProfiles":[]}"""

        val node = testJson.decodeFromString(Node.serializer(), stored)
        assertNull(node.registerConsumerUrl)
        assertNull(node.registerProviderUrl)
    }
}
