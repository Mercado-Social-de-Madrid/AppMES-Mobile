package net.mercadosocial.moneda.features.categories.data

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow
import net.mercadosocial.moneda.database.BaseDao

@Dao
interface CategoriesDao : BaseDao<CategoryEntity> {

    /** In the order the API returned them. */
    @Query("SELECT * FROM CategoryEntity ORDER BY position")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("DELETE FROM CategoryEntity WHERE id NOT IN (:ids)")
    suspend fun deleteAllExcept(ids: List<String>)

    @Query("DELETE FROM CategoryEntity")
    suspend fun deleteAll()

    /** Full-list sync: upsert what the server returned and delete what it no longer has. */
    @Transaction
    suspend fun replaceAll(items: List<CategoryEntity>) {
        upsertAll(items)
        deleteAllExcept(items.map { it.id })
    }
}

@Entity
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val color: String?,
    /** Index in the API response, which is the order the app shows. */
    val position: Int,
)
