package net.mercadosocial.moneda.features.auth.data

import net.mercadosocial.moneda.features.auth.domain.Account
import net.mercadosocial.moneda.features.auth.domain.AccountType
import net.mercadosocial.moneda.util.parseApiLocalDate

/** The account to store after a login (or from the legacy session); null when the data has neither a person nor an entity. */
fun LoginData.toStoredAccount(username: String): StoredAccount? {
    val isEntity = type == StoredAccount.TYPE_ENTITY || (type == null && entity != null && person == null)
    val account = (if (isEntity) entity else person) ?: return null
    return StoredAccount(
        type = if (isEntity) StoredAccount.TYPE_ENTITY else StoredAccount.TYPE_PERSON,
        username = username,
        userId = userId,
        accountId = account.id,
        name = account.name.orEmpty(),
        surname = if (isEntity) null else account.surname.orNullIfBlank(),
        memberId = account.memberId.orNullIfBlank(),
        profileImage = account.profileImage.orNullIfBlank(),
        isGuestAccount = account.isGuestAccount == true,
        guestExpirationDate = account.expirationDate.orNullIfBlank(),
        isIntercoop = account.isIntercoop == true,
        isActive = account.activeOrNull() ?: true,
    )
}

/**
 * The stored account updated from `consumer/` or `provider/` (design D5). Only the fields the profile carries change:
 * it has no guest fields, so those stay as the login stored them (the legacy overwrite lost them). The active state
 * changes only when the profile sends it (U11 design D2).
 */
fun StoredAccount.withProfile(profile: AccountResponse): StoredAccount = copy(
    name = profile.name ?: name,
    surname = if (type == StoredAccount.TYPE_ENTITY) null else profile.surname?.orNullIfBlank() ?: surname,
    memberId = profile.memberId.orNullIfBlank(),
    profileImage = profile.profileImage.orNullIfBlank(),
    isActive = profile.activeOrNull() ?: isActive,
)

fun StoredAccount.toDomainAccount(mediaUrl: String): Account = Account(
    type = if (type == StoredAccount.TYPE_ENTITY) AccountType.Entity else AccountType.Person,
    username = username,
    name = name,
    surname = surname,
    memberId = memberId,
    avatarUrl = profileImage?.let { if (it.startsWith("http")) it else mediaUrl + it },
    guestUntil = if (isGuestAccount) guestExpirationDate?.let(::parseApiLocalDate) else null,
    isGuestAccount = isGuestAccount,
    isIntercoop = isIntercoop,
    isActive = isActive,
)

private fun String?.orNullIfBlank(): String? = this?.takeIf { it.isNotBlank() }
