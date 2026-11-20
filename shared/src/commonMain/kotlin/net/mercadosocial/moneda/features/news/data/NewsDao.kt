package net.mercadosocial.moneda.features.news.data

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow
import net.mercadosocial.moneda.database.BaseDao

@Dao
interface NewsDao : BaseDao<NewsEntity> {

    /** Newest first: ISO-8601 local date-times sort correctly as text. */
    @Query("SELECT * FROM NewsEntity ORDER BY publishedDate DESC")
    fun observeNews(): Flow<List<NewsEntity>>

    @Query("SELECT * FROM NewsEntity WHERE id = :id")
    fun observeNewsById(id: String): Flow<NewsEntity?>

    @Query("DELETE FROM NewsEntity WHERE id NOT IN (:ids)")
    suspend fun deleteAllExcept(ids: List<String>)

    @Query("DELETE FROM NewsEntity")
    suspend fun deleteAll()

    /** Full-list sync: upsert what the server returned and delete what it no longer has. */
    @Transaction
    suspend fun replaceAll(items: List<NewsEntity>) {
        upsertAll(items)
        deleteAllExcept(items.map { it.id })
    }
}

@Entity
data class NewsEntity(
    @PrimaryKey val id: String,
    val title: String,
    val shortDescription: String,
    val description: String,
    val bannerImage: String?,
    val publishedDate: String,
    val moreInfoText: String?,
    val moreInfoUrl: String?,
)
