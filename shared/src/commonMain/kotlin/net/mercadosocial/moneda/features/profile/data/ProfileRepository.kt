package net.mercadosocial.moneda.features.profile.data

import co.touchlab.kermit.Logger
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.onFailure
import net.mercadosocial.moneda.features.profile.domain.legacyBase64

/** Writes to the logged-in member's account (design D1). Nothing is stored here: the session keeps the account. */
class ProfileRepository(private val remoteDS: ProfileRemoteDS) {

    /**
     * Uploads [jpeg] as the profile image and returns the path the server stored it under; an answer without one is an
     * [ApiResult.UnexpectedError].
     */
    suspend fun uploadProfileImage(jpeg: ByteArray): ApiResult<String> {
        val result = when (val response = remoteDS.updateProfileImage(legacyBase64(jpeg))) {
            is ApiResult.Success -> response.data.profileImage?.takeIf { it.isNotBlank() }?.let { ApiResult.Success(it) }
                ?: ApiResult.UnexpectedError(IllegalStateException("profile_image/ answered without a profile_image"))
            is ApiResult.Failure -> response
        }
        return result.onFailure { Logger.w { "uploadProfileImage failed: $it" } }
    }
}
