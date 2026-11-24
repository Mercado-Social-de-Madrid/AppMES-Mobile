package net.mercadosocial.moneda.features.profile.domain

import app.cash.turbine.test
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.auth.data.AuthRemoteDS
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.auth.data.SessionCacheDS
import net.mercadosocial.moneda.features.auth.data.StoredAccount
import net.mercadosocial.moneda.features.profile.data.ProfileRemoteDS
import net.mercadosocial.moneda.features.profile.data.ProfileRepository
import net.mercadosocial.moneda.fixtures.PROFILE_IMAGE_JSON
import net.mercadosocial.moneda.testutil.TestEnvironment
import net.mercadosocial.moneda.testutil.respondJson
import net.mercadosocial.moneda.testutil.testApiEndpoint
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Spec `profile`, "Image processing" and "Profile image upload" (design D1): the use case over the real session. */
class ChangeProfileImageUseCaseTest {

    private class FakeImageProcessor(var result: ByteArray? = byteArrayOf(1, 2, 3)) : ImageProcessor {
        val received = mutableListOf<Pair<ByteArray, Int>>()
        override suspend fun toUprightJpeg(bytes: ByteArray, maxWidth: Int): ByteArray? {
            received += bytes to maxWidth
            return result
        }
    }

    private val env = TestEnvironment { respondJson(PROFILE_IMAGE_JSON) }
    private val cache = SessionCacheDS(env.settings, testJson)
    private val authRepository = AuthRepository(AuthRemoteDS(env.client), cache, env.sessionHolder, testApiEndpoint)
    private val processor = FakeImageProcessor()
    private val useCase = ChangeProfileImageUseCase(processor, ProfileRepository(ProfileRemoteDS(env.client)), authRepository)

    private val guest = StoredAccount(
        type = StoredAccount.TYPE_PERSON, username = "persona@example.org", accountId = "191ed021", name = "Persona",
        surname = "De Prueba", memberId = "1234", profileImage = "profiles/persona.jpg", isGuestAccount = true,
        guestExpirationDate = "2027-01-31", isIntercoop = true, isActive = false,
    )

    init {
        authRepository.storeSession("TEST_API_KEY", guest)
    }

    @Test
    fun successStoresThePathAndTheAccountShowsIt() = runTest {
        val chosen = byteArrayOf(9, 9, 9)

        assertEquals(ApiResult.Success(Unit), useCase(chosen))

        assertContentEquals(chosen, processor.received.single().first)
        assertEquals(800, processor.received.single().second)
        assertEquals(guest.copy(profileImage = "profiles/persona-nueva.jpg"), cache.getAccount())   // nothing else changed
        authRepository.account.test {
            assertEquals("${testApiEndpoint.mediaUrl}profiles/persona-nueva.jpg", awaitItem()?.avatarUrl)
        }
    }

    @Test
    fun anUndecodableImageSendsNothing() = runTest {
        processor.result = null

        assertIs<ApiResult.UnexpectedError>(useCase(byteArrayOf(0)))

        assertTrue(env.requests.isEmpty())
        assertEquals(guest, cache.getAccount())
    }

    @Test
    fun aFailedUploadKeepsTheStoredImage() = runTest {
        env.handler = { respond("<html>Internal Server Error</html>", HttpStatusCode.InternalServerError) }
        assertEquals(500, assertIs<ApiResult.Error>(useCase(byteArrayOf(0))).code)

        env.handler = { throw IllegalStateException("offline") }
        assertIs<ApiResult.NetworkError>(useCase(byteArrayOf(0)))

        assertEquals(guest, cache.getAccount())
    }

    @Test
    fun logoutDuringTheUploadStoresNothing() = runTest {
        env.handler = { authRepository.logout(); respondJson(PROFILE_IMAGE_JSON) }

        assertEquals(ApiResult.Success(Unit), useCase(byteArrayOf(0)))

        assertNull(cache.getAccount())
    }

    @Test
    fun anotherLoginDuringTheUploadStoresNothing() = runTest {
        val other = StoredAccount(name = "Otra", memberId = "99", profileImage = "profiles/otra.jpg")
        env.handler = { authRepository.storeSession("OTHER_API_KEY", other); respondJson(PROFILE_IMAGE_JSON) }

        useCase(byteArrayOf(0))

        assertEquals(other, cache.getAccount())
    }

    @Test
    fun anExpiryDuringTheUploadStoresNothing() = runTest {
        env.handler = { env.sessionHolder.onSessionExpired(); respondJson(PROFILE_IMAGE_JSON) }

        useCase(byteArrayOf(0))

        assertEquals(guest, cache.getAccount())          // the expiry flow clears it; this upload did not touch it
        assertNull(env.sessionHolder.authToken.value)
    }

    @Test
    fun loggedOutSendsNothing() = runTest {
        authRepository.logout()

        assertIs<ApiResult.UnexpectedError>(useCase(byteArrayOf(0)))

        assertTrue(processor.received.isEmpty())
        assertTrue(env.requests.isEmpty())
    }
}
