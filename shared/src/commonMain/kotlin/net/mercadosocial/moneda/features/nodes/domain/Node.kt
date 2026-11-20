package net.mercadosocial.moneda.features.nodes.domain

import kotlinx.serialization.Serializable
import net.mercadosocial.moneda.util.DEFAULT_LANGUAGE

/** A territorial Social Market. It scopes all the content the app shows. Persisted as the selected node. */
@Serializable
data class Node(
    val id: Long,
    val name: String,
    val shortname: String,
    val enabledLangs: List<String> = listOf(DEFAULT_LANGUAGE),
)
