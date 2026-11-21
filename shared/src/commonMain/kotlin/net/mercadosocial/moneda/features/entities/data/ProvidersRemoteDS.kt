package net.mercadosocial.moneda.features.entities.data

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.nodePath
import net.mercadosocial.moneda.api.safeRequest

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
)

@Serializable
data class GalleryResponse(
    @SerialName("photos") val photos: List<PhotoResponse>? = null,
)

@Serializable
data class PhotoResponse(
    @SerialName("photo") val photo: String? = null,
)

/** Only what the list needs; the detail (U4) adds the texts and links. */
@Serializable
data class BenefitResponse(
    @SerialName("active") val active: Boolean? = null,
)
