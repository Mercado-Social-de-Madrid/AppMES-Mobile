package net.mercadosocial.moneda.features.categories.data

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import net.mercadosocial.moneda.api.ApiResult
import net.mercadosocial.moneda.api.nodePath
import net.mercadosocial.moneda.api.safeRequest

class CategoriesRemoteDS(private val client: HttpClient) {

    suspend fun getCategories(nodeId: Long): ApiResult<List<CategoryResponse>> =
        safeRequest { client.get(nodePath(nodeId, "categories/")) }
}

@Serializable
data class CategoryResponse(
    @SerialName("id") val id: String,
    @SerialName("name") val name: String,
    @SerialName("color") val color: String? = null,
)
