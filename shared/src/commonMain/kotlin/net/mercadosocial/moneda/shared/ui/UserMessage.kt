package net.mercadosocial.moneda.shared.ui

import kotlin.random.Random

/** How a message looks (spec `visual-style`, "Legacy messages"): the legacy Toasty success, error and info styles. */
enum class MessageKind { Success, Error, Neutral }

/**
 * A snackbar/alert message queued in a screen's UiState until the screen reports it as shown. Every message so far is
 * a problem (an invalid link, no app, a failed request), so [kind] defaults to [MessageKind.Error]; the login welcome
 * is [MessageKind.Success].
 */
data class UserMessage(
    val text: UiError,
    val id: Long = Random.nextLong(),
    val kind: MessageKind = MessageKind.Error,
)
