package net.mercadosocial.moneda.database

import androidx.room3.AutoMigration
import androidx.room3.ColumnTypeConverters
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import net.mercadosocial.moneda.features.categories.data.CategoriesDao
import net.mercadosocial.moneda.features.categories.data.CategoryEntity
import net.mercadosocial.moneda.features.entities.data.ProviderEntity
import net.mercadosocial.moneda.features.entities.data.ProvidersDao
import net.mercadosocial.moneda.features.news.data.NewsDao
import net.mercadosocial.moneda.features.news.data.NewsEntity
import net.mercadosocial.moneda.features.offers.data.OfferEntity
import net.mercadosocial.moneda.features.offers.data.OffersDao

const val DATABASE_NAME = "mes.db"

@Database(
    version = 4,
    entities = [NewsEntity::class, CategoryEntity::class, ProviderEntity::class, OfferEntity::class],
    autoMigrations = [
        AutoMigration(from = 1, to = 2), // categories and providers tables
        AutoMigration(from = 2, to = 3), // providers.details column
        AutoMigration(from = 3, to = 4), // offers table
    ],
    exportSchema = true,
)
@ConstructedBy(AppDatabaseConstructor::class)
@ColumnTypeConverters(StringListConverter::class, ProviderDetailsConverter::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun newsDao(): NewsDao
    abstract fun categoriesDao(): CategoriesDao
    abstract fun providersDao(): ProvidersDao
    abstract fun offersDao(): OffersDao
}

@Suppress("KotlinNoActualForExpect")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

fun getAppDatabase(builder: RoomDatabase.Builder<AppDatabase>): AppDatabase = builder
    .setDriver(BundledSQLiteDriver())
    .setQueryCoroutineContext(Dispatchers.IO)
    .build()
