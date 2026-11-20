package net.mercadosocial.moneda.features.nodes.data

import net.mercadosocial.moneda.features.nodes.domain.Node
import net.mercadosocial.moneda.util.DEFAULT_LANGUAGE

fun NodeResponse.toDomainNode(): Node = Node(
    id = id,
    name = name,
    shortname = shortname,
    enabledLangs = enabledLangs?.takeIf { it.isNotEmpty() } ?: listOf(DEFAULT_LANGUAGE),
)
