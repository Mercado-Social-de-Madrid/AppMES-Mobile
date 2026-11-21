package net.mercadosocial.moneda.shared.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Pending deep link, fed by the platform entry points and consumed by NavigationViewModel. */
class DeepLinkHolder {
    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending.asStateFlow()

    fun onDeepLink(url: String) {
        _pending.value = url
    }

    fun consume(url: String) {
        _pending.compareAndSet(url, null)
    }
}

/**
 * Maps a supported URL to the back stack to show, or null for an unknown URL. No URL is mapped yet:
 * member-check (`/socia/`), news and offer links are added by the features that own them.
 */
fun parseDeepLink(url: String): List<Routes>? = null
