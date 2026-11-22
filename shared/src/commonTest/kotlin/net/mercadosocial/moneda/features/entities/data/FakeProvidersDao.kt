package net.mercadosocial.moneda.features.entities.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** In-memory ProvidersDao; `replaceAll` is inherited from the interface. */
class FakeProvidersDao : ProvidersDao {
    val rows = MutableStateFlow<List<ProviderEntity>>(emptyList())

    override fun observeProviders(): Flow<List<ProviderEntity>> = rows
    override fun observeProvider(id: String): Flow<ProviderEntity?> = rows.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun upsert(item: ProviderEntity) = upsertAll(listOf(item))
    override suspend fun upsertAll(items: List<ProviderEntity>) =
        rows.update { old -> (old.associateBy { it.id } + items.associateBy { it.id }).values.toList() }
    override suspend fun delete(item: ProviderEntity) = rows.update { list -> list.filterNot { it.id == item.id } }
    override suspend fun deleteAllExcept(ids: List<String>) = rows.update { list -> list.filter { it.id in ids } }
    override suspend fun deleteAll() = rows.update { emptyList() }
}
