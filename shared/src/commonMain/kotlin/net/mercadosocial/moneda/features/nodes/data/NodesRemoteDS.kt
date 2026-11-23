package net.mercadosocial.moneda.features.nodes.data

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.safeRequest

class NodesRemoteDS(private val client: HttpClient) {

    suspend fun getNodes(): ApiResult<List<NodeResponse>> =
        safeRequest { client.get("nodes/") }
}

@Serializable
data class NodeResponse(
    @SerialName("id") val id: Long,
    @SerialName("name") val name: String,
    @SerialName("shortname") val shortname: String,
    @SerialName("visible") val visible: Boolean = true,
    @SerialName("enabled_langs") val enabledLangs: List<String>? = null,
    @SerialName("contact_email") val contactEmail: String? = null,
    @SerialName("webpage_link") val webpageLink: String? = null,
    @SerialName("info_page_url") val infoPageUrl: String? = null,
    @SerialName("self_register_allowed") val selfRegisterAllowed: Boolean = false,
    @SerialName("member_card_enabled") val memberCardEnabled: Boolean = true,
    @SerialName("social_profiles") val socialProfiles: List<SocialProfileResponse>? = null,
    @SerialName("balance_badge") val balanceBadge: String? = null,
    @SerialName("register_consumer_url") val registerConsumerUrl: String? = null,
    @SerialName("register_provider_url") val registerProviderUrl: String? = null,
)

@Serializable
data class SocialProfileResponse(
    @SerialName("name") val name: String = "",
    @SerialName("url") val url: String? = null,
    @SerialName("logo") val logo: String? = null,
)
