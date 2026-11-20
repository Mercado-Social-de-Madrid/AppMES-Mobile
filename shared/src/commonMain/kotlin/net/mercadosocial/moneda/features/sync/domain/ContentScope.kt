package net.mercadosocial.moneda.features.sync.domain

import kotlinx.serialization.Serializable

/** What the stored content belongs to: Room holds content for one node and one content language. */
@Serializable
data class ContentScope(val nodeId: Long?, val language: String)
