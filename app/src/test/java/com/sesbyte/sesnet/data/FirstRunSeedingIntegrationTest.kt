package com.sesbyte.sesnet.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Integration tests for first-run seeding lifecycle and restart persistence (HFR-01).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FirstRunSeedingIntegrationTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var dataStoreFile: File

    @Before
    fun setUp() {
        dataStoreFile = tempFolder.newFile("integration_test.preferences_pb")
    }

    @Test
    fun firstRun_seedsMockupTiles_andSurvivesRestart() = testScope.runTest {
        val dataStore1 = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { dataStoreFile }
        )
        val store1 = AppPreferencesStore(
            dataStore = dataStore1,
            scope = testScope,
            ioDispatcher = testDispatcher,
            debounceMs = 0L
        )
        val repo1 = DefaultQuickAccessRepository(store = store1, scope = testScope)

        // 1. First run: 5 mockup tiles seeded
        val firstRunTiles = repo1.tiles.value
        assertEquals("First run must seed 5 mockup tiles (HFR-01)", 5, firstRunTiles.size)
        assertEquals("YouTube", firstRunTiles[0].title)
        assertEquals("Netflix", firstRunTiles[1].title)
        assertEquals("Google", firstRunTiles[2].title)
        assertEquals("Wikipedia", firstRunTiles[3].title)
        assertEquals("Reddit", firstRunTiles[4].title)

        // Flush to ensure disk commit
        repo1.flush()
        advanceUntilIdle()

        // 2. Simulated app restart: recreate repository with same dataStore
        val repo2 = DefaultQuickAccessRepository(store = store1, scope = testScope)
        val secondRunTiles = repo2.tiles.value
        assertEquals(5, secondRunTiles.size)
        assertEquals("YouTube", secondRunTiles[0].title)
    }

    @Test
    fun userDeletesAllTiles_survivesRestartWithoutReseeding() = testScope.runTest {
        val dataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { dataStoreFile }
        )
        val store = AppPreferencesStore(
            dataStore = dataStore,
            scope = testScope,
            ioDispatcher = testDispatcher,
            debounceMs = 0L
        )
        val repo1 = DefaultQuickAccessRepository(store = store, scope = testScope)

        // Delete all tiles
        val tileIds = repo1.tiles.value.map { it.id }
        for (id in tileIds) {
            repo1.removeTile(id)
        }
        repo1.flush()
        advanceUntilIdle()
        assertTrue("Tiles should be empty after deletion", repo1.tiles.value.isEmpty())

        // Simulated app restart: must NOT re-seed since user intentionally cleared tiles
        val repo2 = DefaultQuickAccessRepository(store = store, scope = testScope)
        assertEquals("Must remain empty after restart without re-seeding", 0, repo2.tiles.value.size)
    }
}
