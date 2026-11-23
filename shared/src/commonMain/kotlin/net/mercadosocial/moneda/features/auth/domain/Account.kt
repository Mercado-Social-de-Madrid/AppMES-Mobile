package net.mercadosocial.moneda.features.auth.domain

import kotlinx.datetime.LocalDate

enum class AccountType { Person, Entity }

/** The logged-in member account (legacy `Data` + `Person` / `Entity`), as the screens need it. */
data class Account(
    val type: AccountType,
    /** What the user logged in with (an e-mail). */
    val username: String,
    val name: String,
    /** A person's surnames; null for an entity. */
    val surname: String?,
    val memberId: String?,
    val avatarUrl: String?,
    /** A guest account's expiry; null for a regular account (or a guest account the API sent no date for). */
    val guestUntil: LocalDate?,
    val isGuestAccount: Boolean,
    /** A person in an intercooperation agreement (`is_intercoop`). */
    val isIntercoop: Boolean = false,
    /** Whether the member is active; false shows the member card's "inactive" banner. */
    val isActive: Boolean = true,
) {
    /** A person's name and surnames, an entity's name (legacy `Data.getName(true)`). */
    val displayName: String
        get() = listOfNotNull(name.takeIf { it.isNotBlank() }, surname?.takeIf { it.isNotBlank() }).joinToString(" ")
}
