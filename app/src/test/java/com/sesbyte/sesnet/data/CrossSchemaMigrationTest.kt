package com.sesbyte.sesnet.data

import com.sesbyte.sesnet.domain.MigrationChain
import com.sesbyte.sesnet.domain.QuickAccessItem
import com.sesbyte.sesnet.domain.SchemaMigration
import com.sesbyte.sesnet.domain.SearchEngine
import com.sesbyte.sesnet.domain.Settings
import com.sesbyte.sesnet.domain.SettingsMigration
import com.sesbyte.sesnet.domain.SiteSettings
import com.sesbyte.sesnet.domain.UserAgentMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Cross-schema migration and data integrity tests (HFR-32, Section 4.5, Section 4.6).
 * Verifies sequential upgrades from legacy/prior schemas, missing step detection, and downgrade rejection.
 */
class CrossSchemaMigrationTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun legacyV0Settings_migratesSuccessfullyToV1() {
        val legacyV0Json = """
            {
                "searchEngine": "Google",
                "cursorSpeed": 4,
                "defaultZoom": 125,
                "clearOnExit": true
            }
        """.trimIndent()

        val chain = MigrationChain(
            targetVersion = 1,
            migrations = listOf(SettingsMigration())
        )

        val migratedJson = chain.migrate(legacyV0Json)
        val parsed = json.decodeFromString<Settings>(migratedJson)

        assertEquals("Schema version must be upgraded to 1", 1, parsed.schemaVersion)
        assertEquals("Search engine normalized to enum", SearchEngine.GOOGLE, parsed.searchEngine)
        assertEquals("User cursorSpeed preserved", 4, parsed.cursorSpeed)
        assertEquals("User defaultZoom preserved", 125, parsed.defaultZoom)
        assertTrue("User clearOnExit preserved", parsed.clearOnExit)
        assertEquals("Default mode populated", "POINTER", parsed.defaultMode)
    }

    @Test
    fun multiStepMigrationChain_runsInStrictAscendingOrder() {
        // Dummy v1 -> v2 migration adding a new simulated telemetry toggle
        val migrationV1ToV2 = object : SchemaMigration {
            override val fromVersion = 1
            override fun migrate(json: JsonObject): JsonObject = buildJsonObject {
                json.forEach { (k, v) -> put(k, v) }
                put("schemaVersion", JsonPrimitive(2))
                put("hardenedFlag", JsonPrimitive(true))
            }
        }

        val chain = MigrationChain(
            targetVersion = 2,
            migrations = listOf(SettingsMigration(), migrationV1ToV2)
        )

        val rawV0 = """{"searchEngine": "DuckDuckGo", "cursorSpeed": 3}"""
        val resultJson = chain.migrate(rawV0)

        val parsedObj = Json.parseToJsonElement(resultJson) as JsonObject
        assertEquals(2, parsedObj["schemaVersion"]?.jsonPrimitive?.int)
        assertEquals(true, parsedObj["hardenedFlag"]?.jsonPrimitive?.content?.toBoolean())
    }

    @Test
    fun missingIntermediateStep_throwsIllegalStateException() {
        // Chain with target 2, but only step 1 -> 2 provided (missing 0 -> 1)
        val migrationV1ToV2 = object : SchemaMigration {
            override val fromVersion = 1
            override fun migrate(json: JsonObject): JsonObject = buildJsonObject {
                json.forEach { (k, v) -> put(k, v) }
                put("schemaVersion", JsonPrimitive(2))
            }
        }

        val chain = MigrationChain(
            targetVersion = 2,
            migrations = listOf(migrationV1ToV2)
        )

        val rawV0 = """{"schemaVersion": 0, "cursorSpeed": 2}"""
        val exception = assertThrows(IllegalStateException::class.java) {
            chain.migrate(rawV0)
        }
        assertTrue("Exception must mention missing migration step", exception.message?.contains("Missing migration step") == true)
    }

    @Test
    fun downgradeAttempt_strictlyRejected() {
        val chain = MigrationChain(
            targetVersion = 1,
            migrations = listOf(SettingsMigration())
        )

        val futureSchemaJson = """{"schemaVersion": 3, "cursorSpeed": 5}"""
        val exception = assertThrows(IllegalArgumentException::class.java) {
            chain.migrate(futureSchemaJson)
        }
        assertTrue("Exception must reject downgrade", exception.message?.contains("Downgrade unsupported") == true)
    }

    @Test
    fun quickAccessAndSiteSettings_surviveRoundtripSerialization() {
        val tile = QuickAccessItem(
            id = "tile-123",
            title = "YouTube TV",
            url = "https://www.youtube.com/tv",
            origin = "https://www.youtube.com",
            createdAt = 1700000000L
        )

        val encodedTile = json.encodeToString(QuickAccessItem.serializer(), tile)
        val decodedTile = json.decodeFromString<QuickAccessItem>(encodedTile)
        assertEquals(tile, decodedTile)

        val siteSettings = SiteSettings(userAgentMode = UserAgentMode.TV, zoomPercent = 150)
        val encodedSite = json.encodeToString(SiteSettings.serializer(), siteSettings)
        val decodedSite = json.decodeFromString<SiteSettings>(encodedSite)
        assertEquals(siteSettings, decodedSite)
    }
}
