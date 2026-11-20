package net.mercadosocial.moneda.api

import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.TEST_HOST
import kotlin.test.Test
import kotlin.test.assertEquals

class ApiEndpointTest {

    private val endpoint = ApiEndpoint(baseUrl = TEST_BASE_URL)

    @Test
    fun urlsAreDerivedFromTheBaseUrl() {
        assertEquals("${TEST_BASE_URL}api/v2/", endpoint.apiUrl)
        assertEquals("${TEST_BASE_URL}media/", endpoint.mediaUrl)
        assertEquals(TEST_HOST, endpoint.host)
    }

    @Test
    fun nodePathScopesAResourceToANode() {
        assertEquals("nodes/2/news/", nodePath(2, "news/"))
    }
}
