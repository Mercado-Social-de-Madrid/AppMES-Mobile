package net.mercadosocial.moneda.features.news.data

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.nodePath
import net.mercadosocial.moneda.api.safeRequest

class NewsRemoteDS(private val client: HttpClient) {

    /** `limit` is sent for parity with the legacy app; the API currently returns every item anyway. */
    suspend fun getNews(nodeId: Long): ApiResult<List<NewsResponse>> =
        safeRequest {
            client.get(nodePath(nodeId, "news/")) { parameter("limit", 100) }
        }

    /** One item, for a detail opened before the next sync stored it (a push, U17). The server wants the slash. */
    suspend fun getNewsItem(nodeId: Long, id: String): ApiResult<NewsResponse> =
        safeRequest { client.get(nodePath(nodeId, "news/$id/")) }
}

@Serializable
data class NewsResponse(
    @SerialName("id") val id: String,
    @SerialName("title") val title: String,
    @SerialName("short_description") val shortDescription: String? = null,
    @SerialName("description") val description: String? = null,
    @SerialName("banner_image") val bannerImage: String? = null,
    @SerialName("published_date") val publishedDate: String,
    @SerialName("more_info_text") val moreInfoText: String? = null,
    @SerialName("more_info_url") val moreInfoUrl: String? = null,
)
