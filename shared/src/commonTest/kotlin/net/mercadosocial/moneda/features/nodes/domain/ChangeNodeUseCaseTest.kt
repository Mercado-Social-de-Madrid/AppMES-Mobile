package net.mercadosocial.moneda.features.nodes.domain

import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.fixtures.LOGIN_PERSON_JSON
import net.mercadosocial.moneda.testutil.AppGraph
import net.mercadosocial.moneda.testutil.respondFixture
import net.mercadosocial.moneda.testutil.respondJson
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Spec `session`, "Logout on node change". */
class ChangeNodeUseCaseTest {

    private val madrid = Node(id = 2, name = "Madrid", shortname = "mad")
    private val aragon = Node(id = 1, name = "Aragón", shortname = "ara")
    private val graph = AppGraph().apply { nodesRepository.selectNode(madrid) }

    private suspend fun logIn() {
        graph.env.handler = { respondJson(LOGIN_PERSON_JSON) }
        graph.authRepository.login("persona@example.org", "secret")
        graph.env.handler = { request -> respondFixture(request) }
    }

    @Test
    fun aDifferentNodeEndsTheSession() = runTest {
        logIn()

        graph.changeNode(aragon)

        assertFalse(graph.authRepository.isLoggedIn())
        assertNull(graph.env.sessionHolder.authToken.value)
        assertNull(graph.sessionCacheDS.getAccount())
    }

    @Test
    fun theSameNodeKeepsTheSession() = runTest {
        logIn()

        graph.changeNode(madrid)

        assertTrue(graph.authRepository.isLoggedIn())
    }
}
