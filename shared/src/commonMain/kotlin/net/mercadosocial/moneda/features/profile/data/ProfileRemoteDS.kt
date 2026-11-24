package net.mercadosocial.moneda.features.profile.data

import io.ktor.client.HttpClient
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.safeRequest

/** Legacy `UserApi.updateProfileImage`. The token is added by the client (`SessionHeaders`). */
class ProfileRemoteDS(private val client: HttpClient) {

    /** Sends the image as [base64] and answers with the stored image's path. */
    suspend fun updateProfileImage(base64: String): ApiResult<ProfileImageBody> =
        safeRequest {
            client.put("profile_image/") {
                contentType(ContentType.Application.Json)
                setBody(ProfileImageBody(profileImage = base64))
            }
        }
}

/** Legacy `ProfileImageReqRes`: the request carries the base64 image, the answer the stored image's path. */
@Serializable
data class ProfileImageBody(@SerialName("profile_image") val profileImage: String? = null)
