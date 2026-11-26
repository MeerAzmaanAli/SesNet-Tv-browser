package com.sesbyte.sesnet.domain

import kotlinx.serialization.json.JsonObject

/**
 * Interface for a single schema upgrade step from [fromVersion] to [toVersion] (HFR-32).
 *
 * Each migration handles exactly one version step (toVersion = fromVersion + 1).
 */
interface SchemaMigration {
    val fromVersion: Int
    val toVersion: Int
        get() = fromVersion + 1

    /**
     * Transforms the given [json] into the upgraded schema version.
     */
    fun migrate(json: JsonObject): JsonObject
}
