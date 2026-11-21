package net.mercadosocial.moneda.features.categories.data

import net.mercadosocial.moneda.features.categories.domain.Category

/** [position] is the item's index in the API response. */
fun CategoryResponse.toDbCategory(position: Int): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    color = color?.takeIf { it.isNotBlank() },
    position = position,
)

fun CategoryEntity.toDomainCategory(): Category = Category(
    id = id,
    name = name,
    color = color,
)
