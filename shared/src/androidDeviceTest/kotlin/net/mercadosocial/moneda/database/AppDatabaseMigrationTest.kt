package net.mercadosocial.moneda.database

import androidx.room3.Room
import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import net.mercadosocial.moneda.features.entities.data.ProviderDetails
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Upgrades of a stored database, checked against the committed `schemas/` (copied into the test APK's assets).
 * Runs on a device: the bundled SQLite driver has no JVM host binary in the Android host tests.
 *
 * A new database version needs its `<version>.json` committed; [everyOldVersionMigratesToTheLatest] then
 * checks its migration with no change here. Add a data test like the ones below when the migration moves data.
 */
@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val file = instrumentation.targetContext.getDatabasePath("migration-test.db")

    @get:Rule
    val helper = MigrationTestHelper(
        instrumentation = instrumentation,
        file = file,
        driver = BundledSQLiteDriver(),
        databaseClass = AppDatabase::class,
        databaseFactory = { AppDatabaseConstructor.initialize() },
    )

    @Before
    @After
    fun deleteDatabase() {
        instrumentation.targetContext.deleteDatabase(file.name)
    }

    @Test
    fun latestSchemaIsTheVersionRoomCreates() = runBlocking {
        val db = getAppDatabase(Room.databaseBuilder<AppDatabase>(instrumentation.targetContext, file.absolutePath))
        db.newsDao().observeNews().first()                    // opens and creates the database
        db.close()

        val created = BundledSQLiteDriver().open(file.absolutePath).use { it.long("PRAGMA user_version") }
        assertEquals(schemaVersions().max().toLong(), created, "commit schemas/<version>.json for the new version")
    }

    @Test
    fun everyOldVersionMigratesToTheLatest() = runBlocking {
        val versions = schemaVersions()
        assertEquals((1..versions.max()).toList(), versions, "a schema version is missing from schemas/")
        versions.dropLast(1).forEach { from ->
            instrumentation.targetContext.deleteDatabase(file.name)
            helper.createDatabase(from).close()
            helper.runMigrationsAndValidate(versions.max()).close()     // throws if the result differs from the schema
        }
    }

    @Test
    fun version1To2KeepsTheNews() = runBlocking {
        helper.createDatabase(1).use { it.insertNews("n1") }

        helper.runMigrationsAndValidate(2).use { db ->
            assertEquals("Noticia n1", db.text("SELECT title FROM NewsEntity WHERE id = 'n1'"))
            assertEquals(0, db.long("SELECT COUNT(*) FROM ProviderEntity"))
            assertEquals(0, db.long("SELECT COUNT(*) FROM CategoryEntity"))
        }
    }

    @Test
    fun version2To3KeepsProvidersWithoutDetails() = runBlocking {
        helper.createDatabase(2).use { db ->
            db.insertNews("n1")
            db.execSQL("INSERT INTO CategoryEntity (id, name, color, position) VALUES ('c1', 'Alimentación', '#00FF00', 0)")
            db.insertProviderV2("p1")
        }

        helper.runMigrationsAndValidate(3).use { db ->
            assertEquals("Crudo p1", db.text("SELECT name FROM ProviderEntity WHERE id = 'p1'"))
            assertEquals("""["c1"]""", db.text("SELECT categoryIds FROM ProviderEntity WHERE id = 'p1'"))
            assertEquals(1, db.long("SELECT hasActiveBenefit FROM ProviderEntity WHERE id = 'p1'"))
            assertEquals(1, db.long("SELECT COUNT(*) FROM ProviderEntity WHERE id = 'p1' AND details IS NULL"))
            assertEquals(1, db.long("SELECT COUNT(*) FROM CategoryEntity"))
            assertEquals(1, db.long("SELECT COUNT(*) FROM NewsEntity"))
        }
    }

    @Test
    fun appReadsAndWritesAProviderMigratedFromVersion2() = runBlocking {
        helper.createDatabase(2).use { it.insertProviderV2("p1") }
        helper.runMigrationsAndValidate(3).close()

        val db = getAppDatabase(Room.databaseBuilder<AppDatabase>(instrumentation.targetContext, file.absolutePath))
        try {
            val dao = db.providersDao()
            val migrated = dao.observeProvider("p1").first()!!
            assertEquals(listOf("c1"), migrated.categoryIds)
            assertNull(migrated.details)                       // "not synced yet": the detail shows the list fields

            dao.upsert(migrated.copy(details = ProviderDetails(shortDescription = "Moda sostenible")))
            assertEquals("Moda sostenible", dao.observeProvider("p1").first()!!.details!!.shortDescription)
        } finally {
            db.close()
        }
    }

    private fun schemaVersions(): List<Int> {
        val folder = checkNotNull(AppDatabase::class.qualifiedName)
        val names = instrumentation.context.assets.list(folder).orEmpty().ifEmpty {
            instrumentation.targetContext.assets.list(folder).orEmpty()
        }
        assertTrue(names.isNotEmpty(), "no schemas in the test assets")
        return names.map { it.removeSuffix(".json").toInt() }.sorted()
    }
}

private fun SQLiteConnection.insertNews(id: String) = execSQL(
    "INSERT INTO NewsEntity (id, title, shortDescription, description, bannerImage, publishedDate, moreInfoText, moreInfoUrl) " +
        "VALUES ('$id', 'Noticia $id', 'Resumen', '<p>Texto</p>', NULL, '2026-11-01', NULL, NULL)",
)

private fun SQLiteConnection.insertProviderV2(id: String) = execSQL(
    "INSERT INTO ProviderEntity (id, name, categoryIds, coverImage, hasActiveBenefit, balanceUrl, latitude, longitude) " +
        """VALUES ('$id', 'Crudo $id', '["c1"]', 'entities/$id.jpg', 1, NULL, 40.39, -3.73)""",
)

private fun SQLiteConnection.text(sql: String): String? = prepare(sql).use { st ->
    check(st.step()) { "no row: $sql" }
    if (st.isNull(0)) null else st.getText(0)
}

private fun SQLiteConnection.long(sql: String): Long = prepare(sql).use { st ->
    check(st.step()) { "no row: $sql" }
    st.getLong(0)
}
