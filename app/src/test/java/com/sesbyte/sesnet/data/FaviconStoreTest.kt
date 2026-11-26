package com.sesbyte.sesnet.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Unit tests for FaviconStore (LRU cache, disk persistence, and letter fallback) (FR-07, D-013).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FaviconStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var faviconsDir: File
    private lateinit var store: DefaultFaviconStore

    @Before
    fun setUp() {
        faviconsDir = tempFolder.newFolder("favicons")
        store = DefaultFaviconStore(
            faviconsDir = faviconsDir,
            ioDispatcher = testDispatcher,
            maxMemoryBytes = 1000 // Small limit for testing eviction
        )
    }

    @Test
    fun getFavicon_emptyStore_returnsNull() = testScope.runTest {
        val result = store.getFavicon("https://example.com")
        assertNull(result)
    }

    @Test
    fun saveAndGetFavicon_memoryAndDiskPersistence() = testScope.runTest {
        val sampleBytes = byteArrayOf(1, 2, 3, 4, 5)
        store.saveFavicon("https://youtube.com", sampleBytes)

        // Memory cache lookup
        val cached = store.getCachedFavicon("https://youtube.com")
        assertArrayEquals(sampleBytes, cached)

        // Async lookup
        val retrieved = store.getFavicon("https://youtube.com")
        assertArrayEquals(sampleBytes, retrieved)
    }

    @Test
    fun lruCacheEviction_evictsOldestWhenLimitExceeded() = testScope.runTest {
        val largeBytes1 = ByteArray(600) { 1 }
        val largeBytes2 = ByteArray(600) { 2 }

        store.saveFavicon("https://site1.com", largeBytes1)
        assertNotNull(store.getCachedFavicon("https://site1.com"))

        // Saving second entry exceeds 1000 bytes, evicting first
        store.saveFavicon("https://site2.com", largeBytes2)
        assertNotNull(store.getCachedFavicon("https://site2.com"))
        assertNull(store.getCachedFavicon("https://site1.com"))

        // But disk file for site1 still exists and can be reloaded
        val reloaded = store.getFavicon("https://site1.com")
        assertArrayEquals(largeBytes1, reloaded)
    }

    @Test
    fun getLetterFallback_producesDeterministicLetterAndColor() {
        val fallback1 = store.getLetterFallback("https://youtube.com", "YouTube")
        assertEquals("Y", fallback1.letter)
        assertNotNull(fallback1.colorHex)
        assert(fallback1.colorHex.startsWith("#"))

        val fallback2 = store.getLetterFallback("https://youtube.com", "YouTube")
        // Must be deterministic
        assertEquals(fallback1.letter, fallback2.letter)
        assertEquals(fallback1.colorHex, fallback2.colorHex)

        val netflixFallback = store.getLetterFallback("https://netflix.com", "Netflix")
        assertEquals("N", netflixFallback.letter)
    }

    @Test
    fun getLetterFallback_emptyTitle_usesDomainFirstLetter() {
        val fallback = store.getLetterFallback("https://wikipedia.org", "")
        assertEquals("W", fallback.letter)
    }
}
