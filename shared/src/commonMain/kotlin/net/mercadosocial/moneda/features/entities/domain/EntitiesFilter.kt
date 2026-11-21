package net.mercadosocial.moneda.features.entities.domain

import kotlinx.serialization.Serializable

/**
 * The filter applied to the entities list (legacy `FilterEntities`, without favourites until U10).
 * Text and categories are filtered on the server; benefits and badge on the device (design D4).
 */
@Serializable
data class EntitiesFilter(
    val text: String = "",
    val categoryIds: Set<String> = emptySet(),
    val withBenefits: Boolean = false,
    val withBadge: Boolean = false,
) {
    /** The search text to send, or null when blank. */
    val searchText: String? get() = text.trim().takeIf { it.isNotEmpty() }

    /** Text or categories: the list comes from a server request. */
    val isServerSide: Boolean get() = searchText != null || categoryIds.isNotEmpty()

    /** Any criterion is set; otherwise the unfiltered list is shown. */
    val isActive: Boolean get() = isServerSide || withBenefits || withBadge

    /**
     * The filter as applied: trimmed text, and no category filter when every category of the node is checked
     * (legacy: none or all categories mean "all").
     */
    fun normalized(allCategoryIds: Set<String>): EntitiesFilter = copy(
        text = text.trim(),
        categoryIds = if (allCategoryIds.isNotEmpty() && categoryIds.containsAll(allCategoryIds)) emptySet() else categoryIds,
    )
}

/** Keeps the entities that pass the device-side criteria; the order is unchanged. */
fun List<Provider>.applyLocalFilters(filter: EntitiesFilter): List<Provider> = filter { provider ->
    (!filter.withBenefits || provider.hasActiveBenefit) && (!filter.withBadge || provider.balanceUrl != null)
}

/**
 * The session's random order: each entity's place depends only on [seed] and its own id, so the same seed
 * always gives the same order, and an entity added or removed by a sync leaves the others' relative order
 * unchanged (unlike `shuffled()`, which would reorder everything).
 */
fun List<Provider>.inSessionOrder(seed: Long): List<Provider> =
    sortedWith(compareBy<Provider> { orderKey(seed, it.id) }.thenBy { it.id })

/** A 64-bit hash of [seed] and [id]: FNV-1a over the id, mixed with the seed by the SplitMix64 finalizer. */
internal fun orderKey(seed: Long, id: String): Long {
    var hash = -3750763034362895579L                       // FNV-1a 64 offset basis (0xcbf29ce484222325)
    for (char in id) {
        hash = (hash xor char.code.toLong()) * 1099511628211L   // FNV-1a 64 prime
    }
    var z = seed xor hash
    z = (z xor (z ushr 30)) * -4658895280553007687L        // 0xbf58476d1ce4e5b9
    z = (z xor (z ushr 27)) * -7723592293110705685L        // 0x94d049bb133111eb
    return z xor (z ushr 31)
}
