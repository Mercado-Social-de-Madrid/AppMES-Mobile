package net.mercadosocial.moneda.features.entities.data

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.nodePath
import net.mercadosocial.moneda.api.safeRequest
import net.mercadosocial.moneda.features.nodes.data.SocialProfileResponse

class ProvidersRemoteDS(private val client: HttpClient) {

    /**
     * Every provider of the node (the API has no paging), or the ones matching [search] (semantic search on
     * the server) and any of [categoryIds]. Blank or empty criteria are not sent.
     */
    suspend fun getProviders(
        nodeId: Long,
        search: String? = null,
        categoryIds: Collection<String> = emptyList(),
    ): ApiResult<List<ProviderResponse>> =
        safeRequest {
            client.get(nodePath(nodeId, "providers/")) {
                search?.trim()?.takeIf { it.isNotEmpty() }?.let { parameter("search", it) }
                if (categoryIds.isNotEmpty()) parameter("categories__in", categoryIds.joinToString(","))
            }
        }
}

@Serializable
data class ProviderResponse(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("categories") val categories: List<String>? = null,
    @SerialName("gallery") val gallery: GalleryResponse? = null,
    @SerialName("profile_image") val profileImage: String? = null,
    @SerialName("benefit") val benefit: BenefitResponse? = null,
    @SerialName("balance_url") val balanceUrl: String? = null,
    @SerialName("is_active") val isActive: Boolean? = null,
    @SerialName("latitude") val latitude: Double? = null,
    @SerialName("longitude") val longitude: Double? = null,
    @SerialName("exact_match") val exactMatch: Boolean? = null,
    @SerialName("similarity") val similarity: Double? = null,
    @SerialName("similarity_level") val similarityLevel: String? = null,
    // Detail fields (U4); the personal and administrative ones (`cif`, `member_id`, `owner`…) are not read.
    @SerialName("short_description") val shortDescription: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("services") val services: String? = null,
    @SerialName("email") val email: String? = null,
    @SerialName("phone_number") val phoneNumber: String? = null,
    @SerialName("webpage_link") val webpageLink: String? = null,
    @SerialName("social_profiles") val socialProfiles: List<SocialProfileResponse>? = null,
    @SerialName("offers") val offers: List<OfferResponse>? = null,
)

@Serializable
data class GalleryResponse(
    @SerialName("photos") val photos: List<PhotoResponse>? = null,
)

@Serializable
data class PhotoResponse(
    @SerialName("photo") val photo: String? = null,
)

@Serializable
data class BenefitResponse(
    @SerialName("active") val active: Boolean? = null,
    @SerialName("benefit_for_members") val benefitForMembers: String? = null,
    @SerialName("benefit_for_entities") val benefitForEntities: String? = null,
    @SerialName("in_person") val inPerson: Boolean? = null,
    @SerialName("online") val online: Boolean? = null,
    @SerialName("includes_intercoop_members") val includesIntercoopMembers: Boolean? = null,
    @SerialName("discount_code") val discountCode: String? = null,
    @SerialName("discount_link_members") val discountLinkMembers: String? = null,
    @SerialName("discount_link_entities") val discountLinkEntities: String? = null,
    @SerialName("discount_link_text") val discountLinkText: String? = null,
)

/** An offer embedded in its provider; the embedded `provider` object and the description are not read. */
@Serializable
data class OfferResponse(
    @SerialName("id") val id: String,
    @SerialName("active") val active: Boolean? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("banner_image") val bannerImage: String? = null,
    @SerialName("end_date") val endDate: String? = null,
)
