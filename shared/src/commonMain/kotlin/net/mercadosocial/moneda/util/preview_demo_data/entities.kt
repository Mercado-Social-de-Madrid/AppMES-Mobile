package net.mercadosocial.moneda.util.preview_demo_data

import net.mercadosocial.moneda.features.categories.domain.Category
import net.mercadosocial.moneda.features.entities.domain.Provider
import net.mercadosocial.moneda.features.entities.domain.SearchMatch
import net.mercadosocial.moneda.features.entities.domain.SimilarityLevel

val previewCategories = listOf(
    Category(id = "food", name = "Alimentación / Bebidas", color = "#65f1e3"),
    Category(id = "community", name = "Desarrollo Comunitario", color = "#c28b32"),
    Category(id = "it", name = "Informática / Electrónica", color = "#4593e8"),
)

val previewProviders = listOf(
    Provider(
        id = "1",
        name = "3 Letras PAN",
        categories = previewCategories.take(1),
        hasActiveBenefit = true,
    ),
    Provider(
        id = "2",
        name = "Biolibere Supermercado Cooperativo",
        categories = previewCategories.take(2),
        hasActiveBenefit = true,
        balanceUrl = "https://example.org/balance/2",
    ),
    Provider(id = "3", name = "ASOCIACIÓN EMPATIA"),
)

val previewSearchResults = listOf(
    Provider(
        id = "4",
        name = "Librecoop",
        categories = previewCategories.drop(2),
        searchMatch = SearchMatch(exact = true, level = SimilarityLevel.Low),
    ),
    Provider(
        id = "5",
        name = "Sirem Wild",
        searchMatch = SearchMatch(exact = false, level = SimilarityLevel.Medium),
    ),
)
