package net.mercadosocial.moneda.api

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ApiWrapperTest {

    @Serializable
    private data class ItemResponse(@SerialName("id") val id: Int)

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")

    private fun client(engine: MockEngine) = HttpClient(engine) {
        expectSuccess = false
        install(ContentNegotiation) { json() }
    }

    @Test
    fun successBodyIsParsed() = runTest {
        val client = client(MockEngine { respond("""{"id": 7}""", HttpStatusCode.OK, jsonHeaders) })

        val result = safeRequest<ItemResponse> { client.get("https://example.org/item/") }

        assertEquals(ApiResult.Success(ItemResponse(7)), result)
    }

    @Test
    fun fieldErrorsAreKeptAndJoinedIntoTheMessage() = runTest {
        val body = """{"email": ["Required.", "Invalid."], "name": ["Too long."]}"""
        val client = client(MockEngine { respond(body, HttpStatusCode.BadRequest, jsonHeaders) })

        val result = safeRequest<ItemResponse> { client.get("https://example.org/item/") }

        val error = assertIs<ApiResult.Error>(result)
        assertEquals(400, error.code)
        assertEquals(mapOf("email" to listOf("Required.", "Invalid."), "name" to listOf("Too long.")), error.fieldErrors)
        assertEquals("Required.\nInvalid.\nToo long.", error.message)
    }

    @Test
    fun detailErrorBecomesTheMessage() = runTest {
        val client = client(MockEngine { respond("""{"detail": "Not found."}""", HttpStatusCode.NotFound, jsonHeaders) })

        val error = assertIs<ApiResult.Error>(safeRequest<ItemResponse> { client.get("https://example.org/item/") })

        assertEquals(404, error.code)
        assertEquals("Not found.", error.message)
    }

    @Test
    fun nonJsonErrorBodyGivesBlankMessage() = runTest {
        val client = client(MockEngine { respond("<html>Bad gateway</html>", HttpStatusCode.BadGateway) })

        val error = assertIs<ApiResult.Error>(safeRequest<ItemResponse> { client.get("https://example.org/item/") })

        assertEquals(502, error.code)
        assertEquals("", error.message)
        assertTrue(error.fieldErrors.isEmpty())
    }

    @Test
    fun unreadableSuccessBodyIsUnexpectedError() = runTest {
        val client = client(MockEngine { respond("""{"unexpected": true}""", HttpStatusCode.OK, jsonHeaders) })

        val result = safeRequest<ItemResponse> { client.get("https://example.org/item/") }

        assertIs<ApiResult.UnexpectedError>(result)
    }

    @Test
    fun nonJsonSuccessBodyIsUnexpectedError() = runTest {
        val client = client(MockEngine { respond("<html>maintenance</html>", HttpStatusCode.OK) })

        val result = safeRequest<ItemResponse> { client.get("https://example.org/item/") }

        assertIs<ApiResult.UnexpectedError>(result)
    }

    @Test
    fun ioFailureIsNetworkError() = runTest {
        val client = client(MockEngine { throw IOException("offline") })

        val result = safeRequest<ItemResponse> { client.get("https://example.org/item/") }

        assertIs<ApiResult.NetworkError>(result)
    }

    @Test
    fun cancellationIsRethrown() = runTest {
        assertFailsWith<CancellationException> {
            safeRequest<ItemResponse> { throw CancellationException("screen closed") }
        }
    }

    @Test
    fun helpersMapAndObserveResults() {
        val failure: ApiResult<Int> = ApiResult.NetworkError(IOException("offline"))
        var seenFailure: ApiResult.Failure? = null
        var seenValue: Int? = null

        val mapped = ApiResult.Success(2).onSuccess { seenValue = it }.map { it * 10 }
        failure.onFailure { seenFailure = it }.map { it * 10 }

        assertEquals(ApiResult.Success(20), mapped)
        assertEquals(2, seenValue)
        assertEquals<ApiResult<Int>?>(failure, seenFailure)
    }
}
