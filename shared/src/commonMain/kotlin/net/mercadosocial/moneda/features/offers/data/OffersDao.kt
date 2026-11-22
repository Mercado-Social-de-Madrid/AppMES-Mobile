package net.mercadosocial.moneda.features.offers.data

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow
import net.mercadosocial.moneda.database.BaseDao

@Dao
interface OffersDao : BaseDao<OfferEntity> {

    /** Newest first (ISO-8601 text sorts by date); offers without a date come last. All offers, current or not. */
    @Query("SELECT * FROM OfferEntity ORDER BY publishedDate DESC")
    fun observeOffers(): Flow<List<OfferEntity>>

    @Query("SELECT * FROM OfferEntity WHERE id = :id")
    fun observeOffer(id: String): Flow<OfferEntity?>

    @Query("DELETE FROM OfferEntity WHERE id NOT IN (:ids)")
    suspend fun deleteAllExcept(ids: List<String>)

    @Query("DELETE FROM OfferEntity")
    suspend fun deleteAll()

    /** Full-list sync: upsert what the server returned and delete what it no longer has. */
    @Transaction
    suspend fun replaceAll(items: List<OfferEntity>) {
        upsertAll(items)
        deleteAllExcept(items.map { it.id })
    }
}

/** One offer of the selected node, as the API sends it (dates as text, parsed when mapping; design D1, D5). */
@Entity
data class OfferEntity(
    @PrimaryKey val id: String,
    val active: Boolean,
    val title: String?,
    val descriptionHtml: String?,
    /** Relative or absolute path as the API returns it; the media URL is added when mapping to the domain. */
    val bannerImage: String?,
    /** From the embedded provider, so a row stands alone (its entity may not be stored). */
    val providerId: String?,
    val providerName: String?,
    val discountPercent: Double?,
    val discountedPrice: Double?,
    val endDate: String?,
    val publishedDate: String?,
)
