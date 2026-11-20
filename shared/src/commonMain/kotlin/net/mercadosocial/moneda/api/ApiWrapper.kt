package net.mercadosocial.moneda.api

import io.ktor.client.call.NoTransformationFoundException
import io.ktor.client.call.body
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import io.ktor.serialization.ContentConvertException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject

sealed interface ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>

    sealed interface Failure : ApiResult<Nothing>

    /** The server answered with a non-2xx status. */
    data class Error(
        val code: Int,
        val message: String,
        val fieldErrors: Map<String, List<String>> = emptyMap(),
    ) : Failure

    /** No answer: offline, timeout, DNS, TLS… */
    data class NetworkError(val exception: Throwable) : Failure

    /** The server answered 2xx but the body could not be read (contract change, wrong content type). */
    data class UnexpectedError(val exception: Throwable) : Failure
}

suspend inline fun <reified T> safeRequest(block: () -> HttpResponse): ApiResult<T> = try {
    val response = block()
    if (response.status.isSuccess()) ApiResult.Success(response.body<T>())
    else response.toApiError()
} catch (e: CancellationException) {
    throw e
} catch (e: ContentConvertException) {
    ApiResult.UnexpectedError(e)
} catch (e: NoTransformationFoundException) {
    ApiResult.UnexpectedError(e)
} catch (e: SerializationException) {
    ApiResult.UnexpectedError(e)
} catch (e: Exception) {
    ApiResult.NetworkError(e)
}

/** Error bodies look like `{"field": ["msg", ...]}` or `{"detail": "msg"}`. */
suspend fun HttpResponse.toApiError(): ApiResult.Error {
    val fieldErrors = try {
        Json.parseToJsonElement(bodyAsText()).jsonObject.toFieldErrors()
    } catch (e: IllegalArgumentException) {
        emptyMap()
    }
    return ApiResult.Error(
        code = status.value,
        message = fieldErrors.values.flatten().joinToString("\n"),
        fieldErrors = fieldErrors,
    )
}

fun JsonObject.toFieldErrors(): Map<String, List<String>> = mapValues { (_, value) ->
    when (value) {
        is JsonArray -> value.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        is JsonPrimitive -> listOfNotNull(value.contentOrNull)
        else -> emptyList()
    }
}

inline fun <T, R> ApiResult<T>.map(transform: (T) -> R): ApiResult<R> = when (this) {
    is ApiResult.Success -> ApiResult.Success(transform(data))
    is ApiResult.Failure -> this
}

inline fun <T> ApiResult<T>.onSuccess(block: (T) -> Unit): ApiResult<T> =
    also { if (it is ApiResult.Success) block(it.data) }

inline fun <T> ApiResult<T>.onFailure(block: (ApiResult.Failure) -> Unit): ApiResult<T> =
    also { if (it is ApiResult.Failure) block(it) }
