package net.mercadosocial.moneda.features.entities.domain

import net.mercadosocial.moneda.features.categories.domain.Category

/**
 * An entity of the selected node: a provider of the social market (API resource `providers/`). The code
 * says "provider", the user sees "entity" (design D1, `data-model.md`).
 */
data class Provider(
    val id: String,
    val name: String,
    /** The known categories, in the entity's order; ids missing from the stored categories are left out. */
    val categories: List<Category> = emptyList(),
    /** First gallery photo, else the profile image; null shows the default banner. */
    val coverImageUrl: String? = null,
    val hasActiveBenefit: Boolean = false,
    /** Link to the entity's social-balance badge; null when it has none. */
    val balanceUrl: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    /** Only on text-search results that carry match information. */
    val searchMatch: SearchMatch? = null,
) {
    /** The categories line of the list item, e.g. "Alimentación, Librería"; empty when none is known. */
    val categoriesText: String get() = categories.joinToString(", ") { it.name }
}

/** How a text search found the entity: the word itself, or semantic similarity at some level. */
data class SearchMatch(val exact: Boolean, val level: SimilarityLevel)

enum class SimilarityLevel {
    Low, Medium, High, Unknown;

    companion object {
        fun fromApi(value: String?): SimilarityLevel = when (value) {
            "low" -> Low
            "medium" -> Medium
            "high" -> High
            else -> Unknown
        }
    }
}
