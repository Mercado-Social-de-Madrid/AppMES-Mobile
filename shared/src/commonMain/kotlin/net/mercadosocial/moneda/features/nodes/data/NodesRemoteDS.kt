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
)
