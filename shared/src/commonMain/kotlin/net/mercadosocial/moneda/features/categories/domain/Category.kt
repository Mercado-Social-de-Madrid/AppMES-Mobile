package net.mercadosocial.moneda.features.categories.domain

/** A category of the selected node's entities. [color] (`#rrggbb`) is kept for the map (U5). */
data class Category(
    val id: String,
    val name: String,
    val color: String? = null,
)
