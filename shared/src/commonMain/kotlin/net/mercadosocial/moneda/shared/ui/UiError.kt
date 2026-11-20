package net.mercadosocial.moneda.shared.ui

import androidx.compose.runtime.Composable
import mes_mobile_app.shared.generated.resources.Res
import mes_mobile_app.shared.generated.resources.error_no_connection
import mes_mobile_app.shared.generated.resources.error_unexpected
import net.mercadosocial.moneda.api.ApiResult
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** Server text or a localized resource. Also used as the text of informational [UserMessage]s. */
sealed interface UiError {
    data class Message(val text: String) : UiError
    data class Resource(val res: StringResource) : UiError
}

fun ApiResult<*>.toUiError(): UiError? = when (this) {
    is ApiResult.Success -> null
    is ApiResult.Error ->
        if (message.isNotBlank()) UiError.Message(message) else UiError.Resource(Res.string.error_unexpected)
    is ApiResult.NetworkError -> UiError.Resource(Res.string.error_no_connection)
    is ApiResult.UnexpectedError -> UiError.Resource(Res.string.error_unexpected)
}

@Composable
fun UiError.asString(): String = when (this) {
    is UiError.Message -> text
    is UiError.Resource -> stringResource(res)
}
