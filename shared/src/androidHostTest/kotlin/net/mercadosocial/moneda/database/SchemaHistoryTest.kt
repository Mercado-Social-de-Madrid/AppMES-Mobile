package net.mercadosocial.moneda.database

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The committed `schemas/` are the history the migrations are generated from, so they must never change.
 * KSP rewrites `schemas/<version>.json` on every build: a build with a changed entity at the old version
 * overwrites that version's schema, and its `AutoMigration` silently becomes empty (doc 02). The device
 * migration tests cannot see it, because the schema and the migration are then wrong in the same way.
 *
 * A new version: pin its `identityHash` here once its entities are final, in the same change.
 */
class SchemaHistoryTest {

    private val pinned = mapOf(
        1 to "886a49cf76ca5e9ef16a725b083212ef",
        2 to "972cc7e788db79b3a66297b171682722",
        3 to "338e2bdcedb0ce798bb72b901856f6b8",
        4 to "33f12567926770da02c759ac4b0abede",
    )

    private val folder = File("schemas/${AppDatabase::class.qualifiedName}")

    private fun identityHash(version: Int): String =
        Json.parseToJsonElement(File(folder, "$version.json").readText())
            .jsonObject.getValue("database").jsonObject.getValue("identityHash").jsonPrimitive.content

    @Test
    fun everySchemaVersionIsPinned() {
        assertTrue(folder.isDirectory, "schemas not found at ${folder.absolutePath}")
        val versions = folder.list().orEmpty().map { it.removeSuffix(".json").toInt() }.sorted()
        assertEquals(
            pinned.keys.sorted(), versions,
            "a new database version: pin its identityHash in SchemaHistoryTest",
        )
    }

    @Test
    fun committedSchemasAreUnchanged() {
        pinned.forEach { (version, hash) ->
            assertEquals(
                hash, identityHash(version),
                "schemas/$version.json changed: if an entity changed without bumping the database version, restore it " +
                    "with `git checkout`, bump the version and rebuild (doc 02); if this is the new version, update its pin",
            )
        }
    }
}
