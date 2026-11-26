package com.sesbyte.sesnet.data

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest
import kotlin.math.abs

/**
 * Default implementation of [FaviconStore] (FR-07, D-013, Section 4.5).
 *
 * Caches favicon byte arrays in an in-memory [LinkedHashMap] LRU cache bounded by [maxMemoryBytes]
 * (default 2 MB) and persists 96 px WebP/PNG icons under [faviconsDir].
 */
class DefaultFaviconStore(
    private val faviconsDir: File,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val maxMemoryBytes: Int = 2 * 1024 * 1024
) : FaviconStore {

    companion object {
        /**
         * Accessible, high-contrast theme color palette for deterministic letter tiles (D-013).
         */
        private val PALETTE = listOf(
            "#E50914", // Netflix / YouTube Crimson Red
            "#1A73E8", // Google Blue
            "#EA4335", // Coral Red
            "#34A853", // Green
            "#FBBC05", // Amber Gold
            "#FF4500", // Reddit Orange
            "#6C5CE7", // Purple
            "#00CEC9"  // Teal Cyan
        )
    }

    private val lock = Any()
    private var currentMemoryBytes: Int = 0

    // Access-ordered LinkedHashMap implementing LRU caching
    private val memoryCache = object : LinkedHashMap<String, ByteArray>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?): Boolean {
            return currentMemoryBytes > maxMemoryBytes
        }
    }

    init {
        if (!faviconsDir.exists()) {
            faviconsDir.mkdirs()
        }
    }

    override suspend fun getFavicon(origin: String): ByteArray? {
        val key = normalizeOrigin(origin)

        // 1. Memory cache check
        synchronized(lock) {
            memoryCache[key]?.let { return it }
        }

        // 2. Disk read on IO dispatcher
        return withContext(ioDispatcher) {
            val file = getFileForOrigin(key)
            if (file.exists() && file.isFile) {
                try {
                    val bytes = file.readBytes()
                    putInMemoryCache(key, bytes)
                    bytes
                } catch (_: Exception) {
                    null
                }
            } else {
                null
            }
        }
    }

    override suspend fun saveFavicon(origin: String, bytes: ByteArray) {
        val key = normalizeOrigin(origin)
        putInMemoryCache(key, bytes)

        withContext(ioDispatcher) {
            val file = getFileForOrigin(key)
            try {
                file.writeBytes(bytes)
            } catch (_: Exception) {
                // Ignore write failures gracefully
            }
        }
    }

    override fun getCachedFavicon(origin: String): ByteArray? {
        val key = normalizeOrigin(origin)
        synchronized(lock) {
            return memoryCache[key]
        }
    }

    override fun getLetterFallback(origin: String, title: String): LetterTileInfo {
        val trimmedTitle = title.trim()
        val letter = if (trimmedTitle.isNotEmpty()) {
            trimmedTitle.first().uppercase()
        } else {
            val host = com.sesbyte.sesnet.domain.SiteCompatibilityProfile.extractHost(origin)
                ?: normalizeOrigin(origin)
            host.filter { it.isLetter() }.firstOrNull()?.uppercase() ?: "?"
        }

        val hash = abs(origin.trim().lowercase().hashCode())
        val color = PALETTE[hash % PALETTE.size]

        return LetterTileInfo(letter = letter, colorHex = color)
    }

    private fun putInMemoryCache(key: String, bytes: ByteArray) {
        synchronized(lock) {
            val existing = memoryCache.put(key, bytes)
            currentMemoryBytes += bytes.size
            if (existing != null) {
                currentMemoryBytes -= existing.size
            }
            while (currentMemoryBytes > maxMemoryBytes && memoryCache.isNotEmpty()) {
                val iterator = memoryCache.iterator()
                if (iterator.hasNext()) {
                    val entry = iterator.next()
                    currentMemoryBytes -= entry.value.size
                    iterator.remove()
                } else {
                    break
                }
            }
        }
    }

    private fun normalizeOrigin(origin: String): String {
        return origin.trim().lowercase().removeSuffix("/")
    }

    private fun getFileForOrigin(normalizedOrigin: String): File {
        val md = MessageDigest.getInstance("SHA-256")
        val digest = md.digest(normalizedOrigin.toByteArray())
        val hash = digest.joinToString("") { "%02x".format(it) }
        return File(faviconsDir, "$hash.webp")
    }
}
