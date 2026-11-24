package net.mercadosocial.moneda.features.membercheck.data

import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.test.runTest
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.membercheck.domain.MemberStatus
import net.mercadosocial.moneda.fixtures.MEMBER_STATUS_ACTIVE_JSON
import net.mercadosocial.moneda.fixtures.MEMBER_STATUS_INACTIVE_JSON
import net.mercadosocial.moneda.fixtures.MEMBER_STATUS_NOT_FOUND_HTML
import net.mercadosocial.moneda.testutil.TEST_BASE_URL
import net.mercadosocial.moneda.testutil.TestEnvironment
import net.mercadosocial.moneda.testutil.respondJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Spec `member-check`, "Member status check" and "Member status errors" (legacy `UserInteractor.getMemberStatus`). */
class MemberCheckRepositoryTest {

    private val env = TestEnvironment { respondJson(MEMBER_STATUS_ACTIVE_JSON) }
    private val repository = MemberCheckRepository(MemberCheckRemoteDS(env.client))

    @Test
    fun activeMemberAndTheRequest() = runTest {
        assertEquals(ApiResult.Success(MemberStatus(memberId = "1234", isActive = true)), repository.check("mad", "1234"))
        assertEquals("${TEST_BASE_URL}api/v2/member_status/?city=mad&member_id=1234", env.requests.single().url.toString())
    }

    @Test
    fun inactiveMember() = runTest {
        env.handler = { respondJson(MEMBER_STATUS_INACTIVE_JSON) }
        assertEquals(ApiResult.Success(MemberStatus(memberId = "1234", isActive = false)), repository.check("mad", "1234"))
    }

    @Test
    fun unknownMemberIs404() = runTest {
        env.handler = { respond(MEMBER_STATUS_NOT_FOUND_HTML, HttpStatusCode.NotFound) }
        assertEquals(404, assertIs<ApiResult.Error>(repository.check("mad", "0")).code)
    }

    @Test
    fun serverErrorOfflineAndUnreadableBody() = runTest {
        env.handler = { respond("<html>Internal Server Error</html>", HttpStatusCode.InternalServerError) }
        assertEquals(500, assertIs<ApiResult.Error>(repository.check("mad", "1234")).code)

        env.handler = { throw IllegalStateException("offline") }
        assertIs<ApiResult.NetworkError>(repository.check("mad", "1234"))

        env.handler = { respondJson("""["not a status"]""") }
        assertIs<ApiResult.UnexpectedError>(repository.check("mad", "1234"))
    }

    @Test
    fun valuesAreEncodedInTheQuery() = runTest {
        repository.check("mad", "12 34")
        assertEquals("${TEST_BASE_URL}api/v2/member_status/?city=mad&member_id=12+34", env.requests.single().url.toString())
    }
}
