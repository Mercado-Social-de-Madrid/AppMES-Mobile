package net.mercadosocial.moneda.features.membercheck.data

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.safeRequest

/** Legacy `UserApi.getMemberStatus`. Public: it answers without a token (probed 2026-11-24). */
class MemberCheckRemoteDS(private val client: HttpClient) {

    /** 404 for an unknown member or node; the server fails with 500 without a member id, so never send a blank one. */
    suspend fun getMemberStatus(city: String, memberId: String): ApiResult<MemberStatusResponse> =
        safeRequest {
            client.get("member_status/") {
                parameter("city", city)
                parameter("member_id", memberId)
            }
        }
}

/** Legacy `api/model/MemberStatus`; only `is_active` is used (the legacy app ignored the rest too). */
@Serializable
data class MemberStatusResponse(
    @SerialName("city") val city: String? = null,
    @SerialName("is_active") val isActive: Boolean = false,
    @SerialName("is_guest_account") val isGuestAccount: Boolean? = null,
    @SerialName("is_intercoop") val isIntercoop: Boolean? = null,
    @SerialName("member_type") val memberType: String? = null,
)
