package net.mercadosocial.moneda.features.entities.data

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow
import net.mercadosocial.moneda.database.BaseDao

@Dao
interface ProvidersDao : BaseDao<ProviderEntity> {

    /** No meaningful order: the list draws its own per session (`inSessionOrder`). */
    @Query("SELECT * FROM ProviderEntity")
    fun observeProviders(): Flow<List<ProviderEntity>>

    @Query("SELECT * FROM ProviderEntity WHERE id = :id")
    fun observeProvider(id: String): Flow<ProviderEntity?>

    @Query("DELETE FROM ProviderEntity WHERE id NOT IN (:ids)")
    suspend fun deleteAllExcept(ids: List<String>)

    @Query("DELETE FROM ProviderEntity")
    suspend fun deleteAll()

    /** Full-list sync: upsert what the server returned and delete what it no longer has. */
    @Transaction
    suspend fun replaceAll(items: List<ProviderEntity>) {
        upsertAll(items)
        deleteAllExcept(items.map { it.id })
    }
}

/** The list's fields as columns, and the detail's in one JSON column ([details], design D1 of U4). */
@Entity
data class ProviderEntity(
    @PrimaryKey val id: String,
    val name: String,
    val categoryIds: List<String>,
    /** Relative or absolute path as the API returns it; the media URL is added when mapping to the domain. */
    val coverImage: String?,
    val hasActiveBenefit: Boolean,
    val balanceUrl: String?,
    val latitude: Double?,
    val longitude: Double?,
    /** Null for a row stored by version 2 until the next sync, or when the stored JSON no longer decodes. */
    val details: ProviderDetails? = null,
)
