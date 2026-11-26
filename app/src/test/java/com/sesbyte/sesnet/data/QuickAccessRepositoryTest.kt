package com.sesbyte.sesnet.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.sesbyte.sesnet.domain.TileRules
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Unit tests for QuickAccessRepository operations (FR-03 to FR-06, HFR-01, HFR-30).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class QuickAccessRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var store: AppPreferencesStore
    private lateinit var repository: DefaultQuickAccessRepository

    @Before
    fun setUp() {
        val file = tempFolder.newFile("test_tiles.preferences_pb")
        val dataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { file }
        )
        store = AppPreferencesStore(
            dataStore = dataStore,
            scope = testScope,
            ioDispatcher = testDispatcher,
            debounceMs = 0L
        )
        repository = DefaultQuickAccessRepository(
            store = store,
            scope = testScope
        )
    }

    @Test
    fun firstRun_seedsFiveMockupTiles() = testScope.runTest {
        val initialTiles = repository.tiles.value
        assertEquals("Must seed 5 mockup tiles on first run (HFR-01)", 5, initialTiles.size)
        assertEquals("YouTube", initialTiles[0].title)
        assertEquals("Netflix", initialTiles[1].title)
        assertEquals("Google", initialTiles[2].title)
        assertEquals("Wikipedia", initialTiles[3].title)
        assertEquals("Reddit", initialTiles[4].title)
    }

    @Test
    fun addTile_validTile_appendsAndPersists() = testScope.runTest {
        val result = repository.addTile("GitHub", "https://github.com")
        assertEquals(TileRules.ValidationResult.Valid, result)

        val currentTiles = repository.tiles.value
        assertEquals(6, currentTiles.size)
        assertEquals("GitHub", currentTiles.last().title)
        assertEquals("https://github.com", currentTiles.last().url)

        val found = repository.findByOrigin("https://github.com")
        assertNotNull(found)
        assertEquals("GitHub", found?.title)
    }

    @Test
    fun addTile_duplicateOrigin_rejects() = testScope.runTest {
        // YouTube already seeded
        val duplicateResult = repository.addTile("My YouTube", "https://www.youtube.com/feed")
        assertTrue(duplicateResult is TileRules.ValidationResult.DuplicateOrigin)
        assertEquals(5, repository.tiles.value.size)
    }

    @Test
    fun updateTile_updatesTitleAndUrl() = testScope.runTest {
        val youtubeId = repository.tiles.value.first { it.title == "YouTube" }.id
        val updateResult = repository.updateTile(youtubeId, "YouTube TV", "https://tv.youtube.com")
        assertEquals(TileRules.ValidationResult.Valid, updateResult)

        val updated = repository.tiles.value.first { it.id == youtubeId }
        assertEquals("YouTube TV", updated.title)
        assertEquals("https://tv.youtube.com", updated.url)
    }

    @Test
    fun removeTile_removesSuccessfully() = testScope.runTest {
        val netflixId = repository.tiles.value.first { it.title == "Netflix" }.id
        val removed = repository.removeTile(netflixId)
        assertTrue(removed)

        assertEquals(4, repository.tiles.value.size)
        assertFalse(repository.tiles.value.any { it.id == netflixId })
    }

    @Test
    fun moveTile_reordersItemsCorrectly() = testScope.runTest {
        // Move Reddit (index 4) to front (index 0)
        val success = repository.moveTile(fromIndex = 4, toIndex = 0)
        assertTrue(success)

        val current = repository.tiles.value
        assertEquals("Reddit", current[0].title)
        assertEquals("YouTube", current[1].title)
    }

    @Test
    fun moveTile_invalidIndices_returnsFalse() = testScope.runTest {
        val result = repository.moveTile(fromIndex = -1, toIndex = 10)
        assertFalse(result)
    }

    @Test
    fun flush_executesWithoutError() = testScope.runTest {
        repository.addTile("DuckDuckGo", "https://duckduckgo.com")
        repository.flush()
        advanceUntilIdle()
        assertNotNull(repository.findByOrigin("https://duckduckgo.com"))
    }

    @Test
    fun appRestart_preservesTileModifications_andDoesNotRevertToDefaults() = testScope.runTest {
        advanceUntilIdle()
        assertEquals(5, repository.tiles.value.size)

        // User removes Netflix and adds DuckDuckGo
        val netflixId = repository.tiles.value.first { it.title == "Netflix" }.id
        repository.removeTile(netflixId)
        repository.addTile("DuckDuckGo", "https://duckduckgo.com")
        repository.flush()
        advanceUntilIdle()

        assertEquals(5, repository.tiles.value.size)
        assertFalse(repository.tiles.value.any { it.title == "Netflix" })
        assertTrue(repository.tiles.value.any { it.title == "DuckDuckGo" })

        // Simulate app restart by creating a new repository with the same store
        val restartedRepo = DefaultQuickAccessRepository(
            store = store,
            scope = testScope
        )
        advanceUntilIdle()

        // Verify that on restart, the user's modifications are preserved and did NOT revert to default
        val restartedTiles = restartedRepo.tiles.value
        assertEquals(5, restartedTiles.size)
        assertFalse("Deleted tile must not reappear after restart", restartedTiles.any { it.title == "Netflix" })
        assertTrue("Added tile must be retained after restart", restartedTiles.any { it.title == "DuckDuckGo" })
    }
}
