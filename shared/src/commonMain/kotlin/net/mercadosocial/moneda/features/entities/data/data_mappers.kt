package net.mercadosocial.moneda.features.entities.data

import net.mercadosocial.moneda.features.categories.domain.Category
import net.mercadosocial.moneda.features.entities.domain.Provider
import net.mercadosocial.moneda.features.entities.domain.SearchMatch
import net.mercadosocial.moneda.features.entities.domain.SimilarityLevel

/** Inactive entities (`is_active: false`) are never stored nor shown (spec `entities-list`). */
val ProviderResponse.isListed: Boolean get() = isActive != false

fun List<ProviderResponse>.toDbProviders(): List<ProviderEntity> = filter { it.isListed }.map { it.toDbProvider() }

fun ProviderResponse.toDbProvider(): ProviderEntity = ProviderEntity(
    id = id,
    name = name,
    categoryIds = categories.orEmpty(),
    coverImage = gallery?.photos.orEmpty().firstNotNullOfOrNull { it.photo?.takeIf(String::isNotBlank) }
        ?: profileImage?.takeIf { it.isNotBlank() },
    hasActiveBenefit = benefit != null && benefit.active != false,     // a benefit without `active` counts (legacy rule)
    balanceUrl = balanceUrl?.takeIf { it.isNotBlank() },
    latitude = latitude,
    longitude = longitude,
)

/** Set only when both `exact_match` and `similarity` are present (legacy `isSearchResult()`). */
fun ProviderResponse.toSearchMatch(): SearchMatch? =
    if (exactMatch != null && similarity != null) SearchMatch(exact = exactMatch, level = SimilarityLevel.fromApi(similarityLevel))
    else null

/** A search result, which is shown but never stored. */
fun ProviderResponse.toDomainProvider(categories: List<Category>, mediaUrl: String): Provider =
    toDbProvider().toDomainProvider(categories = categories, mediaUrl = mediaUrl, searchMatch = toSearchMatch())

/** Category ids that are not among [categories] are dropped. */
fun ProviderEntity.toDomainProvider(
    categories: List<Category>,
    mediaUrl: String,
    searchMatch: SearchMatch? = null,
): Provider {
    val byId = categories.associateBy { it.id }
    return Provider(
        id = id,
        name = name,
        categories = categoryIds.mapNotNull { byId[it] },
        coverImageUrl = coverImage?.let { if (it.startsWith("http")) it else mediaUrl + it },
        hasActiveBenefit = hasActiveBenefit,
        balanceUrl = balanceUrl,
        latitude = latitude,
        longitude = longitude,
        searchMatch = searchMatch,
    )
}
