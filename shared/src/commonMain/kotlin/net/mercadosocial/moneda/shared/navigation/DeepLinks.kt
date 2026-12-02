package net.mercadosocial.moneda.shared.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import net.mercadosocial.moneda.features.membercheck.domain.MemberLinkResult
import net.mercadosocial.moneda.features.membercheck.domain.parseMemberLink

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
 * Maps a supported URL to the back stack to show, or null for an unknown URL (doc 04). Mapped so far: member card
 * links `<publicUrl>socia/…` (U12) → the member check dialog over [base]: the home screen, or the onboarding or node
 * selection before a node is chosen (then nobody is logged in, and the dialog explains that only entities can
 * check). An invalid member link still opens the dialog, which says so. News and offer links come with the features
 * that own them.
 */
fun parseDeepLink(url: String, publicUrl: String, base: Routes): List<Routes>? {
    return when (val result = parseMemberLink(url, publicUrl)) {
        is MemberLinkResult.Valid -> listOf(base, Routes.MemberCheck(city = result.link.city, memberId = result.link.memberId))
        MemberLinkResult.Invalid -> listOf(base, Routes.MemberCheck(city = null, memberId = null))
        MemberLinkResult.NotAMemberLink -> null
    }
}
