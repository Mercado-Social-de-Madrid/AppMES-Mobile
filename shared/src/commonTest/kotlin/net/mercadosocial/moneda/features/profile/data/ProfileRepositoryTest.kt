package net.mercadosocial.moneda.features.profile.data

import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.profile.domain.legacyBase64
import net.mercadosocial.moneda.fixtures.PROFILE_IMAGE_JSON
import net.mercadosocial.moneda.fixtures.PROFILE_IMAGE_WITHOUT_PATH_JSON
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.TestEnvironment
import net.mercadosocial.moneda.testutil.respondJson
import net.mercadosocial.moneda.testutil.testJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Spec `profile`, "Profile image upload" (legacy `UserInteractor.updateProfileImage`). Answers are synthetic. */
class ProfileRepositoryTest {

    private val env = TestEnvironment { respondJson(PROFILE_IMAGE_JSON) }.apply { sessionHolder.setAuthToken("TEST_API_KEY") }
    private val repository = ProfileRepository(ProfileRemoteDS(env.client))
    private val jpeg = ByteArray(200) { it.toByte() }

    private fun HttpRequestData.bodyText() = (body as OutgoingContent.ByteArrayContent).bytes().decodeToString()

    @Test
    fun uploadSendsTheLegacyBodyWithTheToken() = runTest {
        assertEquals(ApiResult.Success("profiles/persona-nueva.jpg"), repository.uploadProfileImage(jpeg))

        val request = env.requests.single()
        assertEquals(HttpMethod.Put, request.method)
        assertEquals("${TEST_BASE_URL}api/v2/profile_image/", request.url.toString())
        assertEquals("Token TEST_API_KEY", request.headers[HttpHeaders.Authorization])
        assertEquals("application/json", request.body.contentType?.withoutParameters().toString())
        val body = testJson.parseToJsonElement(request.bodyText()).jsonObject
        assertEquals(setOf("profile_image"), body.keys)
        assertEquals(legacyBase64(jpeg), body.getValue("profile_image").jsonPrimitive.content)
    }

    @Test
    fun anAnswerWithoutThePathIsUnexpected() = runTest {
        env.handler = { respondJson(PROFILE_IMAGE_WITHOUT_PATH_JSON) }
        assertIs<ApiResult.UnexpectedError>(repository.uploadProfileImage(jpeg))

        env.handler = { respondJson("""{"profile_image": ""}""") }
        assertIs<ApiResult.UnexpectedError>(repository.uploadProfileImage(jpeg))
    }

    @Test
    fun serverErrorOfflineAndUnreadableBody() = runTest {
        env.handler = { respond("<html>Internal Server Error</html>", HttpStatusCode.InternalServerError) }
        assertEquals(500, assertIs<ApiResult.Error>(repository.uploadProfileImage(jpeg)).code)

        env.handler = { throw IllegalStateException("offline") }
        assertIs<ApiResult.NetworkError>(repository.uploadProfileImage(jpeg))

        env.handler = { respondJson("""["not an image answer"]""") }
        assertIs<ApiResult.UnexpectedError>(repository.uploadProfileImage(jpeg))
    }
}
