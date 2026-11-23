package net.mercadosocial.moneda.features.auth.data

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.safeRequest

/** Legacy `AuthApi` + the profile reads of `UserApi`. The token is added by the client (`SessionHeaders`). */
class AuthRemoteDS(private val client: HttpClient) {

    suspend fun login(username: String, password: String): ApiResult<LoginResponse> =
        safeRequest {
            client.post("login/") {
                contentType(ContentType.Application.Json)
                setBody(LoginRequest(username = username, password = password))
            }
        }

    /** The success body is not read (the legacy app ignored it too). */
    suspend fun resetPassword(email: String): ApiResult<Unit> =
        safeRequest {
            client.post("reset_password/") {
                contentType(ContentType.Application.Json)
                setBody(ResetPasswordRequest(email = email))
            }
        }

    /** The logged-in person's profile (`consumer/`). */
    suspend fun getPersonProfile(): ApiResult<AccountResponse> = safeRequest { client.get("consumer/") }

    /** The logged-in entity's profile (`provider/`). */
    suspend fun getEntityProfile(): ApiResult<AccountResponse> = safeRequest { client.get("provider/") }
}

@Serializable
data class LoginRequest(
    @SerialName("username") val username: String,
    @SerialName("password") val password: String,
)

@Serializable
data class ResetPasswordRequest(@SerialName("email") val email: String)

@Serializable
data class LoginResponse(
    @SerialName("success") val success: Boolean = false,
    @SerialName("data") val data: LoginData? = null,
)

/**
 * The login's `data`. Also the shape of the legacy `shared_user_data` (Gson of the legacy `Data`), which adds
 * `username` and has no `type`.
 */
@Serializable
data class LoginData(
    @SerialName("api_key") val apiKey: String? = null,
    @SerialName("user_id") val userId: Long? = null,
    @SerialName("type") val type: String? = null,
    @SerialName("person") val person: AccountResponse? = null,
    @SerialName("entity") val entity: AccountResponse? = null,
    @SerialName("username") val username: String? = null,
)

/**
 * A person or an entity as the login, `consumer/` and `provider/` send it: only the fields the app keeps (design
 * D2). Personal fields (`nif`, `cif`, `email`, `address`, `city`) are not read.
 */
@Serializable
data class AccountResponse(
    @SerialName("id") val id: String? = null,
    @SerialName("member_id") val memberId: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("surname") val surname: String? = null,
    @SerialName("profile_image") val profileImage: String? = null,
    @SerialName("is_guest_account") val isGuestAccount: Boolean? = null,
    @SerialName("expiration_date") val expirationDate: String? = null,
    @SerialName("is_intercoop") val isIntercoop: Boolean? = null,
    /** Sent by `login/`, `consumer/` and `provider/`. */
    @SerialName("is_active") val isActive: Boolean? = null,
    /** Sent by `login/` only (as `!is_active` on the test server). */
    @SerialName("inactive") val inactive: Boolean? = null,
)

/**
 * Whether the member is active: `is_active` when sent, else `!inactive`, else unknown (null). The legacy
 * `Account.isActive()` was `active | !inactive` over Gson defaults (`false`), so a profile without `inactive` always
 * counted as active; this keeps its intent without that bug (design D2, user decision 2026-11-23).
 */
fun AccountResponse.activeOrNull(): Boolean? = isActive ?: inactive?.let { !it }
