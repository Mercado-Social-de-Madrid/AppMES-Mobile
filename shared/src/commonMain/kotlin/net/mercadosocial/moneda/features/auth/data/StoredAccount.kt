package net.mercadosocial.moneda.features.auth.data

import kotlinx.serialization.Serializable

/**
 * The logged-in account as kept in Settings (design D2); the token is in `SecureStorage`, never here. Every field has
 * a default, so a record written by an older version still decodes.
 */
@Serializable
data class StoredAccount(
    /** `person` or `entity`. */
    val type: String = TYPE_PERSON,
    /** What the user typed to log in (an e-mail), as the legacy app kept it. */
    val username: String = "",
    val userId: Long? = null,
    val accountId: String? = null,
    val name: String = "",
    val surname: String? = null,
    val memberId: String? = null,
    /** Path or URL as the API sends it; the media URL is added when mapping to the domain. */
    val profileImage: String? = null,
    val isGuestAccount: Boolean = false,
    /** `yyyy-MM-dd`, only for guest accounts (when the API sends it). */
    val guestExpirationDate: String? = null,
    val isIntercoop: Boolean = false,
    /** Whether the member is active (`AccountResponse.activeOrNull`); a record written before U11 reads as active. */
    val isActive: Boolean = true,
) {
    companion object {
        const val TYPE_PERSON = "person"
        const val TYPE_ENTITY = "entity"
    }
}
