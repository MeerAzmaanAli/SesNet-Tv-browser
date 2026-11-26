package com.sesbyte.sesnet.data

import com.sesbyte.sesnet.domain.QuickAccessItem
import com.sesbyte.sesnet.domain.TileRules
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository interface for managing Quick Access tiles on Home (FR-03 to FR-06, Section 4.5).
 *
 * Exposes an in-memory [StateFlow] as the single source of truth.
 * Operations are persisted to DataStore with 500 ms debouncing.
 */
interface QuickAccessRepository {

    /**
     * Observable stream of current Quick Access tiles in display order.
     */
    val tiles: StateFlow<List<QuickAccessItem>>

    /**
     * Adds a new tile after validating title, URL, duplicate origin, and 24-tile soft cap.
     */
    suspend fun addTile(title: String, url: String): TileRules.ValidationResult

    /**
     * Updates an existing tile's title and URL.
     */
    suspend fun updateTile(id: String, title: String, url: String): TileRules.ValidationResult

    /**
     * Removes the tile with the given [id].
     * @return true if a tile was removed, false otherwise.
     */
    suspend fun removeTile(id: String): Boolean

    /**
     * Reorders a tile from [fromIndex] to [toIndex].
     * @return true if reordered successfully, false if indices were invalid.
     */
    suspend fun moveTile(fromIndex: Int, toIndex: Int): Boolean

    /**
     * Finds an existing tile matching [origin], or null if none exists.
     */
    fun findByOrigin(origin: String): QuickAccessItem?

    /**
     * Immediately flushes any pending debounced writes to disk (HFR-08).
     */
    suspend fun flush()
}
