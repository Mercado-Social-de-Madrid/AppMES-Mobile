package net.mercadosocial.moneda.shared.ui

import androidx.compose.runtime.Composable

/** iOS has no system back button; the swipe-back gesture is handled by NavDisplay. */
@Composable
actual fun AppBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
