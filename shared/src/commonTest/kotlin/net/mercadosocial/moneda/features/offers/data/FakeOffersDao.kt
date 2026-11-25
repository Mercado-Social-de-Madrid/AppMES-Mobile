package net.mercadosocial.moneda.features.offers.data

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlin.time.Duration

/** In-memory OffersDao: same ordering as the real query (no date last); `replaceAll` is inherited. */
class FakeOffersDao : OffersDao {
    val rows = MutableStateFlow<List<OfferEntity>>(emptyList())

    override fun observeOffers(): Flow<List<OfferEntity>> =
        rows.map { list -> list.sortedWith(compareByDescending(nullsFirst()) { it.publishedDate }) }
    /** How long the by-id query takes to emit after a change: Room re-queries off the caller, a moment after a write. */
    var byIdDelay: Duration = Duration.ZERO

    override fun observeOffer(id: String): Flow<OfferEntity?> =
        rows.map { list -> list.firstOrNull { it.id == id } }.onEach { delay(byIdDelay) }
    override suspend fun upsert(item: OfferEntity) = upsertAll(listOf(item))
    override suspend fun upsertAll(items: List<OfferEntity>) =
        rows.update { old -> (old.associateBy { it.id } + items.associateBy { it.id }).values.toList() }
    override suspend fun delete(item: OfferEntity) = rows.update { list -> list.filterNot { it.id == item.id } }
    override suspend fun deleteAllExcept(ids: List<String>) = rows.update { list -> list.filter { it.id in ids } }
    override suspend fun deleteAll() = rows.update { emptyList() }
}
