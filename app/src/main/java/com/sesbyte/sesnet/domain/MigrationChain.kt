package com.sesbyte.sesnet.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Executes ordered, sequential schema migrations on persisted JSON documents (HFR-32).
 *
 * Guarantees that documents from any older version can be safely upgraded to [targetVersion],
 * preventing user data or settings loss across app updates.
 */
class MigrationChain(
    val targetVersion: Int,
    migrations: List<SchemaMigration> = emptyList()
) {
    private val migrationMap: Map<Int, SchemaMigration> = migrations.associateBy { it.fromVersion }

    /**
     * Upgrades [rawJson] to [targetVersion].
     *
     * @param rawJson The raw JSON string stored in preferences.
     * @return Upgraded JSON string at [targetVersion].
     * @throws IllegalArgumentException if the document version is greater than [targetVersion] (downgrade).
     * @throws IllegalStateException if a required intermediate migration step is missing.
     */
    fun migrate(rawJson: String): String {
        if (rawJson.isBlank()) return rawJson

        val parsed = Json.parseToJsonElement(rawJson)
        if (parsed !is JsonObject) return rawJson

        val upgraded = migrate(parsed)
        return Json.encodeToString(JsonObject.serializer(), upgraded)
    }

    /**
     * Upgrades [jsonObject] to [targetVersion].
     */
    fun migrate(jsonObject: JsonObject): JsonObject {
        var currentVersion = jsonObject["schemaVersion"]?.jsonPrimitive?.intOrNull ?: 0

        if (currentVersion == targetVersion) {
            return jsonObject
        }

        if (currentVersion > targetVersion) {
            throw IllegalArgumentException(
                "Downgrade unsupported: stored schema version $currentVersion > target version $targetVersion"
            )
        }

        var currentObj = jsonObject
        while (currentVersion < targetVersion) {
            val migration = migrationMap[currentVersion]
                ?: throw IllegalStateException(
                    "Missing migration step from version $currentVersion to ${currentVersion + 1} (target: $targetVersion)"
                )
            currentObj = migration.migrate(currentObj)
            val newVersion = currentObj["schemaVersion"]?.jsonPrimitive?.intOrNull
                ?: migration.toVersion
            check(newVersion == currentVersion + 1) {
                "Migration from $currentVersion produced invalid version $newVersion (expected ${currentVersion + 1})"
            }
            currentVersion = newVersion
        }

        return currentObj
    }
}
