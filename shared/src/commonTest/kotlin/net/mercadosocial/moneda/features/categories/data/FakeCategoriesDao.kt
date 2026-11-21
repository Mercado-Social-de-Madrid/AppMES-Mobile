package net.mercadosocial.moneda.features.categories.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory CategoriesDao: same ordering as the real query; `replaceAll` is inherited from the interface. */
class FakeCategoriesDao : CategoriesDao {
    val rows = MutableStateFlow<List<CategoryEntity>>(emptyList())

    override fun observeCategories(): Flow<List<CategoryEntity>> = rows.map { list -> list.sortedBy { it.position } }
    override suspend fun upsert(item: CategoryEntity) = upsertAll(listOf(item))
    override suspend fun upsertAll(items: List<CategoryEntity>) =
        rows.update { old -> (old.associateBy { it.id } + items.associateBy { it.id }).values.toList() }
    override suspend fun delete(item: CategoryEntity) = rows.update { list -> list.filterNot { it.id == item.id } }
    override suspend fun deleteAllExcept(ids: List<String>) = rows.update { list -> list.filter { it.id in ids } }
    override suspend fun deleteAll() = rows.update { emptyList() }
}
