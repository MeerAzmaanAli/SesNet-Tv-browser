package com.sesbyte.sesnet.domain

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Migrates legacy unversioned (v0) Settings JSON to schemaVersion 1 (HFR-32).
 */
class SettingsMigration : SchemaMigration {
    override val fromVersion: Int = 0
    override val toVersion: Int = 1

    override fun migrate(json: JsonObject): JsonObject {
        return buildJsonObject {
            // Copy existing entries
            json.forEach { (key, value) ->
                put(key, value)
            }

            // Explicitly set schemaVersion to 1
            put("schemaVersion", JsonPrimitive(1))

            // Normalize searchEngine to uppercase enum name
            val rawEngine = json["searchEngine"]?.jsonPrimitive?.content
            if (rawEngine != null) {
                val resolved = SearchEngine.fromDisplayName(rawEngine)
                put("searchEngine", JsonPrimitive(resolved.name))
            } else {
                put("searchEngine", JsonPrimitive(SearchEngine.DUCK_DUCK_GO.name))
            }

            // Ensure required defaults exist
            if (!json.containsKey("defaultMode")) {
                put("defaultMode", JsonPrimitive("POINTER"))
            }
            if (!json.containsKey("cursorSize")) {
                put("cursorSize", JsonPrimitive("MEDIUM"))
            }
            if (!json.containsKey("cursorColor")) {
                put("cursorColor", JsonPrimitive("DEFAULT"))
            }
        }
    }
}
