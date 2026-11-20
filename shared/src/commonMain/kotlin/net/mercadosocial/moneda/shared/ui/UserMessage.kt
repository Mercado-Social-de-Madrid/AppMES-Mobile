package net.mercadosocial.moneda.shared.ui

import kotlin.random.Random

/** A snackbar/alert message queued in a screen's UiState until the screen reports it as shown. */
data class UserMessage(
    val text: UiError,
    val id: Long = Random.nextLong(),
)
