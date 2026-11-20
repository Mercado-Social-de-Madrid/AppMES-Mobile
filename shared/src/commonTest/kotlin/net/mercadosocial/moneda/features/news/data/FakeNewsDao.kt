package net.mercadosocial.moneda.features.news.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory NewsDao: same ordering as the real query; `replaceAll` is inherited from the interface. */
class FakeNewsDao : NewsDao {
    val rows = MutableStateFlow<List<NewsEntity>>(emptyList())

    override fun observeNews(): Flow<List<NewsEntity>> = rows.map { list -> list.sortedByDescending { it.publishedDate } }
    override fun observeNewsById(id: String): Flow<NewsEntity?> = rows.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun upsert(item: NewsEntity) = upsertAll(listOf(item))
    override suspend fun upsertAll(items: List<NewsEntity>) =
        rows.update { old -> (old.associateBy { it.id } + items.associateBy { it.id }).values.toList() }
    override suspend fun delete(item: NewsEntity) = rows.update { list -> list.filterNot { it.id == item.id } }
    override suspend fun deleteAllExcept(ids: List<String>) = rows.update { list -> list.filter { it.id in ids } }
    override suspend fun deleteAll() = rows.update { emptyList() }
}
