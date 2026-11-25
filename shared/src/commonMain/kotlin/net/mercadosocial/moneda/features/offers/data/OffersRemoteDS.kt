package net.mercadosocial.moneda.features.offers.data

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.nodePath
import net.mercadosocial.moneda.api.safeRequest

class OffersRemoteDS(private val client: HttpClient) {

    /** Every offer of the node, current or not (legacy `OffersApi.getOffers`, same `limit`). */
    suspend fun getOffers(nodeId: Long): ApiResult<List<OfferResponse>> =
        safeRequest {
            client.get(nodePath(nodeId, "offers/")) { parameter("limit", 100) }
        }

    /** One offer, for a detail opened before the next sync stored it (a push, U17). The server wants the slash. */
    suspend fun getOffer(nodeId: Long, id: String): ApiResult<OfferResponse> =
        safeRequest { client.get(nodePath(nodeId, "offers/$id/")) }
}

/** `nodes/{n}/offers/` item. The `*_es` / `*_eu` copies and `begin_date` are not read (design D1). */
@Serializable
data class OfferResponse(
    @SerialName("id") val id: String,
    @SerialName("active") val active: Boolean? = null,
    @SerialName("title") val title: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("banner_image") val bannerImage: String? = null,
    @SerialName("discount_percent") val discountPercent: Double? = null,
    @SerialName("discounted_price") val discountedPrice: Double? = null,
    @SerialName("end_date") val endDate: String? = null,
    @SerialName("published_date") val publishedDate: String? = null,
    @SerialName("provider") val provider: OfferProviderResponse? = null,
)

/** The offer's entity as the offer embeds it; `profile_image` and `webpage_link` are not read. */
@Serializable
data class OfferProviderResponse(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String? = null,
)
