package com.sesbyte.sesnet.data

/**
 * Storage and caching engine for website favicons (FR-07, D-013, Section 4.5).
 *
 * Maintains a small in-memory LRU cache (~2 MB) backed by disk storage under `files/favicons/`.
 * Fallback is a deterministic colored letter tile.
 */
interface FaviconStore {

    /**
     * Retrieves favicon image bytes for [origin], checking memory cache first then disk.
     * Returns null if no favicon is cached.
     */
    suspend fun getFavicon(origin: String): ByteArray?

    /**
     * Persists favicon image [bytes] for [origin] to both memory cache and disk.
     */
    suspend fun saveFavicon(origin: String, bytes: ByteArray)

    /**
     * Synchronously checks in-memory cache for [origin] without triggering disk I/O.
     */
    fun getCachedFavicon(origin: String): ByteArray?

    /**
     * Computes deterministic letter and theme color fallback (FR-07, D-013).
     */
    fun getLetterFallback(origin: String, title: String): LetterTileInfo
}
