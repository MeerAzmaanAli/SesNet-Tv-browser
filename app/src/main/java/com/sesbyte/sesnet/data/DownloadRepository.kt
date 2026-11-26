package com.sesbyte.sesnet.data

import com.sesbyte.sesnet.domain.DownloadItem
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository interface for managing downloaded files and their metadata (Section 4.4).
 */
interface DownloadRepository {

    /**
     * Observable stream of all tracked downloads.
     */
    val downloads: StateFlow<List<DownloadItem>>

    /**
     * Adds a new download item or updates an existing item by ID.
     */
    suspend fun addOrUpdate(item: DownloadItem)

    /**
     * Deletes a download from metadata and deletes the underlying physical file.
     *
     * @return true if the item was found and deleted, false otherwise.
     */
    suspend fun delete(id: String): Boolean

    /**
     * Retrieves a download item by its unique ID.
     */
    suspend fun getById(id: String): DownloadItem?
}
