package net.mercadosocial.moneda.shared.ui

import androidx.compose.runtime.Composable

/** Intercepts the system back action (e.g. a form with unsaved changes). Ordinary back is handled by NavDisplay. */
@Composable
expect fun AppBackHandler(enabled: Boolean = true, onBack: () -> Unit)
