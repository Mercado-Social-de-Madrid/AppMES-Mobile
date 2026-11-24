package net.mercadosocial.moneda.features.profile.domain

import co.touchlab.kermit.Logger
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.features.auth.data.AuthRepository
import net.mercadosocial.moneda.features.profile.data.ProfileRepository

/**
 * "Cambiar imagen" (spec `profile`; legacy `ProfilePresenter.onImagePicked`): processes the chosen image, uploads it
 * and stores the returned path in the session's account, which every screen observes (design D1).
 */
class ChangeProfileImageUseCase(
    private val imageProcessor: ImageProcessor,
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository,
) {

    /**
     * [ApiResult.Success] when the image was uploaded (also when the session ended meanwhile, whose account is then
     * left as it is); [ApiResult.UnexpectedError] without a request when [image] is not an image or nobody is logged in.
     */
    suspend operator fun invoke(image: ByteArray): ApiResult<Unit> {
        val token = authRepository.sessionToken()
            ?: return ApiResult.UnexpectedError(IllegalStateException("No session to change the profile image of"))
        val jpeg = imageProcessor.toUprightJpeg(image)
        if (jpeg == null) {
            Logger.w { "The chosen profile image could not be decoded (${image.size} bytes)" }
            return ApiResult.UnexpectedError(IllegalArgumentException("Not an image"))
        }
        return when (val upload = profileRepository.uploadProfileImage(jpeg)) {
            is ApiResult.Success -> {
                if (!authRepository.setProfileImage(upload.data, whileToken = token)) {
                    Logger.i { "The session ended during the profile image upload: its answer is not stored" }
                }
                ApiResult.Success(Unit)
            }
            is ApiResult.Failure -> upload
        }
    }
}
