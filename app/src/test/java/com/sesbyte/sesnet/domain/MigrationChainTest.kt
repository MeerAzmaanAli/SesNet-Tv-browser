package com.sesbyte.sesnet.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.fail
import org.junit.Test

/**
 * Unit tests for schema version migrations and the migration chain (HFR-32).
 */
class MigrationChainTest {

    @Test
    fun upToDateDocument_returnsUnmodified() {
        val chain = MigrationChain(targetVersion = 1, migrations = listOf(SettingsMigration()))
        val v1Json = buildJsonObject {
            put("schemaVersion", JsonPrimitive(1))
            put("searchEngine", JsonPrimitive("DUCK_DUCK_GO"))
        }

        val result = chain.migrate(v1Json)
        assertEquals(v1Json, result)
    }

    @Test
    fun v0ToV1SettingsMigration_upgradesSuccessfully() {
        val chain = MigrationChain(targetVersion = 1, migrations = listOf(SettingsMigration()))

        // Legacy JSON without schemaVersion and with display name for search engine
        val v0Json = buildJsonObject {
            put("searchEngine", JsonPrimitive("DuckDuckGo"))
            put("cursorSpeed", JsonPrimitive(4))
        }

        val upgraded = chain.migrate(v0Json)
        assertEquals(1, upgraded["schemaVersion"]?.jsonPrimitive?.int)
        assertEquals("DUCK_DUCK_GO", upgraded["searchEngine"]?.jsonPrimitive?.content)
        assertEquals("POINTER", upgraded["defaultMode"]?.jsonPrimitive?.content)
        assertEquals("MEDIUM", upgraded["cursorSize"]?.jsonPrimitive?.content)
        assertEquals("DEFAULT", upgraded["cursorColor"]?.jsonPrimitive?.content)
        assertEquals(4, upgraded["cursorSpeed"]?.jsonPrimitive?.int)

        // Can deserialize to strongly-typed Settings model
        val jsonString = Json.encodeToString(JsonObject.serializer(), upgraded)
        val settings = Json.decodeFromString<Settings>(jsonString)
        assertEquals(1, settings.schemaVersion)
        assertEquals(SearchEngine.DUCK_DUCK_GO, settings.searchEngine)
        assertEquals(4, settings.cursorSpeed)
    }

    @Test
    fun multiStepMigration_executesSequentially() {
        val migration0to1 = object : SchemaMigration {
            override val fromVersion: Int = 0
            override val toVersion: Int = 1
            override fun migrate(json: JsonObject): JsonObject = buildJsonObject {
                json.forEach { (k, v) -> put(k, v) }
                put("schemaVersion", JsonPrimitive(1))
                put("step1", JsonPrimitive(true))
            }
        }

        val migration1to2 = object : SchemaMigration {
            override val fromVersion: Int = 1
            override val toVersion: Int = 2
            override fun migrate(json: JsonObject): JsonObject = buildJsonObject {
                json.forEach { (k, v) -> put(k, v) }
                put("schemaVersion", JsonPrimitive(2))
                put("step2", JsonPrimitive(true))
            }
        }

        val chain = MigrationChain(
            targetVersion = 2,
            migrations = listOf(migration0to1, migration1to2)
        )

        val v0 = buildJsonObject { put("key", JsonPrimitive("val")) }
        val v2 = chain.migrate(v0)

        assertEquals(2, v2["schemaVersion"]?.jsonPrimitive?.int)
        assertEquals("true", v2["step1"]?.jsonPrimitive?.content)
        assertEquals("true", v2["step2"]?.jsonPrimitive?.content)
        assertEquals("val", v2["key"]?.jsonPrimitive?.content)
    }

    @Test
    fun downgradeAttempt_throwsIllegalArgumentException() {
        val chain = MigrationChain(targetVersion = 1, migrations = emptyList())
        val v2Json = buildJsonObject {
            put("schemaVersion", JsonPrimitive(2))
        }

        try {
            chain.migrate(v2Json)
            fail("Expected IllegalArgumentException for downgrade")
        } catch (e: IllegalArgumentException) {
            assertNotNull(e.message)
            assert(e.message!!.contains("Downgrade unsupported"))
        }
    }

    @Test
    fun missingIntermediateStep_throwsIllegalStateException() {
        // Migration from 0->1 is missing, only 1->2 provided
        val migration1to2 = object : SchemaMigration {
            override val fromVersion: Int = 1
            override val toVersion: Int = 2
            override fun migrate(json: JsonObject): JsonObject = json
        }

        val chain = MigrationChain(targetVersion = 2, migrations = listOf(migration1to2))
        val v0 = buildJsonObject { put("schemaVersion", JsonPrimitive(0)) }

        try {
            chain.migrate(v0)
            fail("Expected IllegalStateException for missing step")
        } catch (e: IllegalStateException) {
            assertNotNull(e.message)
            assert(e.message!!.contains("Missing migration step from version 0 to 1"))
        }
    }

    @Test
    fun rawStringMigrate_handlesEmptyAndValidJson() {
        val chain = MigrationChain(targetVersion = 1, migrations = listOf(SettingsMigration()))

        assertEquals("", chain.migrate(""))
        assertEquals("   ", chain.migrate("   "))

        val rawV0 = "{\"searchEngine\":\"Google\"}"
        val upgradedString = chain.migrate(rawV0)
        assert(upgradedString.contains("\"schemaVersion\":1"))
        assert(upgradedString.contains("\"searchEngine\":\"GOOGLE\""))
    }
}
