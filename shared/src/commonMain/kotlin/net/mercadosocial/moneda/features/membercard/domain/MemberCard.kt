package net.mercadosocial.moneda.features.membercard.domain

import net.mercadosocial.moneda.api.ApiEndpoint
import net.mercadosocial.moneda.features.auth.domain.Account
import net.mercadosocial.moneda.features.auth.domain.AccountType
import net.mercadosocial.moneda.features.nodes.domain.Node

/** The label under the member's name (legacy `member_entity` / `member_intercoop` / `member_consumer`). */
enum class MemberType { Provider, Intercoop, Consumer }

/** What the member card shows for the logged-in account (spec `member-card`). */
data class MemberCard(
    val name: String,
    val type: MemberType,
    /** Null when the account has none: the card then shows an error instead of the number and the QR code. */
    val memberId: String?,
    /** What the QR code encodes; null exactly when [memberId] is. */
    val qrText: String?,
    val avatarUrl: String?,
    val isActive: Boolean,
)

/**
 * The card of [account] in [node] (legacy `MemberCardPresenter.refreshData`): an entity is a provider whatever its
 * intercoop flag, then an intercoop person, then a consumer, in the legacy order of checks.
 */
fun memberCardFor(account: Account, node: Node, endpoint: ApiEndpoint): MemberCard {
    val memberId = account.memberId?.takeIf { it.isNotBlank() }
    return MemberCard(
        name = account.displayName,
        type = when {
            account.type == AccountType.Entity -> MemberType.Provider
            account.isIntercoop -> MemberType.Intercoop
            else -> MemberType.Consumer
        },
        memberId = memberId,
        qrText = memberId?.let { endpoint.memberCardUrl(city = node.shortname, memberId = it) },
        avatarUrl = account.avatarUrl,
        isActive = account.isActive,
    )
}
