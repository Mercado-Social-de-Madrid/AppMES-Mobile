package net.mercadosocial.moneda.features.auth.data

import app.cash.turbine.test
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.auth.domain.AccountType
import net.mercadosocial.moneda.fixtures.ENTITY_PROFILE_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_ENTITY_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_PERSON_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_UNKNOWN_USER_JSON
import net.mercadosocial.moneda.fixtures.LOGIN_WRONG_PASSWORD_JSON
import net.mercadosocial.moneda.fixtures.PERSON_PROFILE_JSON
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.TestEnvironment
import net.mercadosocial.moneda.testutil.respondJson
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import io.ktor.client.engine.mock.respond
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Spec `session`: login, errors, password reset, the stored session, refresh, logout and orphan accounts. */
class AuthRepositoryTest {

    private val env = TestEnvironment { respondJson(LOGIN_PERSON_JSON) }
    private val cache = SessionCacheDS(env.settings, testJson)
    private val repository = AuthRepository(AuthRemoteDS(env.client), cache, env.sessionHolder, testApiEndpoint)

    private fun HttpRequestData.bodyText() = (body as OutgoingContent.ByteArrayContent).bytes().decodeToString()

    @Test
    fun personLoginStoresTheSession() = runTest {
        val result = repository.login("persona@example.org", "secret")

        assertIs<ApiResult.Success<*>>(result)
        val request = env.requests.single()
        assertEquals("${TEST_BASE_URL}api/v2/login/", request.url.toString())
        assertEquals("""{"username":"persona@example.org","password":"secret"}""", request.bodyText())
        assertEquals("TEST_API_KEY", env.sessionHolder.authToken.value)
        assertEquals("1234", cache.getAccount()?.memberId)
        assertTrue(repository.isLoggedIn())
        repository.account.test { assertEquals("Persona De Prueba", awaitItem()?.displayName) }
    }

    @Test
    fun entityLogin() = runTest {
        env.handler = { respondJson(LOGIN_ENTITY_JSON) }

        val result = assertIs<ApiResult.Success<*>>(repository.login("entidad@example.org", "secret"))

        assertEquals(AccountType.Entity, (result.data as net.mercadosocial.moneda.features.auth.domain.Account).type)
        assertEquals(StoredAccount.TYPE_ENTITY, cache.getAccount()?.type)
    }

    @Test
    fun theTokenGoesOnTheNextRequest() = runTest {
        repository.login("persona@example.org", "secret")
        env.handler = { respondJson(PERSON_PROFILE_JSON) }

        repository.refreshAccount()

        assertEquals("Token TEST_API_KEY", env.requests.last().headers[HttpHeaders.Authorization])
        assertEquals("${TEST_BASE_URL}api/v2/consumer/", env.requests.last().url.toString())
    }

    @Test
    fun wrongPasswordStoresNothing() = runTest {
        env.handler = { respondJson(LOGIN_WRONG_PASSWORD_JSON, HttpStatusCode.BadRequest) }

        val result = assertIs<ApiResult.Error>(repository.login("persona@example.org", "wrong"))

        assertEquals(400, result.code)
        assertNull(env.sessionHolder.authToken.value)
        assertNull(cache.getAccount())
    }

    @Test
    fun unknownUserKeepsTheServerMessage() = runTest {
        env.handler = { respondJson(LOGIN_UNKNOWN_USER_JSON, HttpStatusCode.NotFound) }

        val result = assertIs<ApiResult.Error>(repository.login("nadie@example.org", "x"))

        assertEquals("Usuario no encontrado.", result.message)
        assertFalse(repository.isLoggedIn())
    }

    @Test
    fun serverErrorOfflineAndUnreadableBodyStoreNothing() = runTest {
        env.handler = { respond("<html>Internal Server Error</html>", HttpStatusCode.InternalServerError) }
        assertIs<ApiResult.Error>(repository.login("a@example.org", "x"))

        env.handler = { throw IllegalStateException("offline") }
        assertIs<ApiResult.NetworkError>(repository.login("a@example.org", "x"))

        env.handler = { respondJson("""["not a login"]""") }
        assertIs<ApiResult.UnexpectedError>(repository.login("a@example.org", "x"))

        assertFalse(repository.isLoggedIn())
    }

    @Test
    fun loginAnsweredWithoutASessionIsAnUnexpectedError() = runTest {
        env.handler = { respondJson("""{"success": false}""") }

        assertIs<ApiResult.UnexpectedError>(repository.login("a@example.org", "x"))
        assertNull(env.sessionHolder.authToken.value)
    }

    @Test
    fun resetPassword() = runTest {
        env.handler = { respondJson("{}") }
        assertIs<ApiResult.Success<Unit>>(repository.resetPassword("persona@example.org"))
        assertEquals("${TEST_BASE_URL}api/v2/reset_password/", env.requests.last().url.toString())
        assertEquals("""{"email":"persona@example.org"}""", env.requests.last().bodyText())

        env.handler = { respond("", HttpStatusCode.NotFound) }                // the live server, unknown e-mail
        val failure = assertIs<ApiResult.Error>(repository.resetPassword("nadie@example.org"))
        assertEquals("", failure.message)                                      // the screen shows the generic error
    }

    @Test
    fun personRefreshUpdatesTheAccount() = runTest {
        repository.login("persona@example.org", "secret")
        env.handler = { respondJson(PERSON_PROFILE_JSON.replace("\"name\": \"Persona\"", "\"name\": \"Persona Nueva\"")) }

        assertIs<ApiResult.Success<Unit>>(repository.refreshAccount())

        assertEquals("Persona Nueva", cache.getAccount()?.name)
    }

    @Test
    fun entityRefreshCallsProvider() = runTest {
        env.handler = { respondJson(LOGIN_ENTITY_JSON) }
        repository.login("entidad@example.org", "secret")
        env.handler = { respondJson(ENTITY_PROFILE_JSON) }

        repository.refreshAccount()

        assertEquals("${TEST_BASE_URL}api/v2/provider/", env.requests.last().url.toString())
        assertEquals("Entidad de Prueba", cache.getAccount()?.name)
    }

    @Test
    fun failedRefreshKeepsTheAccount() = runTest {
        repository.login("persona@example.org", "secret")
        env.handler = { throw IllegalStateException("offline") }

        assertIs<ApiResult.NetworkError>(repository.refreshAccount())

        assertEquals("Persona", cache.getAccount()?.name)
        assertTrue(repository.isLoggedIn())
    }

    @Test
    fun refreshRejectedTokenEndsTheSession() = runTest {
        repository.login("persona@example.org", "secret")
        env.handler = { respondJson("""{"detail": "Token inválido."}""", HttpStatusCode.Unauthorized) }

        repository.refreshAccount()

        assertNull(env.sessionHolder.authToken.value)
        assertTrue(env.sessionHolder.sessionExpired.value)
        repository.account.test { assertNull(awaitItem()) }
    }

    @Test
    fun refreshWithoutASessionSendsNothing() = runTest {
        assertIs<ApiResult.Success<Unit>>(repository.refreshAccount())
        assertTrue(env.requests.isEmpty())
    }

    @Test
    fun logoutRemovesTokenAndAccount() = runTest {
        repository.login("persona@example.org", "secret")

        repository.logout()

        assertNull(env.sessionHolder.authToken.value)
        assertNull(cache.getAccount())
        repository.account.test { assertNull(awaitItem()) }
    }

    @Test
    fun accountWithoutTokenIsLoggedOutAndCleared() = runTest {
        cache.setAccount(StoredAccount(name = "Restored from a backup"))

        repository.account.test { assertNull(awaitItem()) }
        assertFalse(repository.isLoggedIn())

        repository.clearOrphanAccount()
        assertNull(cache.getAccount())
    }

    @Test
    fun orphanCheckKeepsAValidSession() = runTest {
        repository.login("persona@example.org", "secret")

        repository.clearOrphanAccount()

        assertTrue(repository.isLoggedIn())
    }
}
