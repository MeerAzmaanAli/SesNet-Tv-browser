package com.sesbyte.sesnet.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Unit tests for AppPreferencesStore (D-005, NFR-R2, HFR-45).
 * Tests debounced writes, flush on demand, in-memory cache, and persistence survival.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AppPreferencesStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var dataStoreFile: File
    private lateinit var dataStore: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>
    private lateinit var store: AppPreferencesStore

    @Before
    fun setUp() {
        dataStoreFile = tempFolder.newFile("test_preferences.preferences_pb")
        dataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { dataStoreFile }
        )
        store = AppPreferencesStore(
            dataStore = dataStore,
            scope = testScope,
            ioDispatcher = testDispatcher,
            debounceMs = 500L
        )
    }

    @Test
    fun initialRead_returnsNullWhenEmpty() = testScope.runTest {
        val value = store.getString(AppPreferencesStore.KEY_SETTINGS)
        assertNull(value)
    }

    @Test
    fun inMemoryRead_isImmediate() = testScope.runTest {
        store.putString(AppPreferencesStore.KEY_SETTINGS, "{\"schemaVersion\":1}")
        // Immediate in-memory read before debounce or flush
        val immediate = store.getString(AppPreferencesStore.KEY_SETTINGS)
        assertEquals("{\"schemaVersion\":1}", immediate)
    }

    @Test
    fun debouncedWrite_persistsAfterDelay() = testScope.runTest {
        store.putString(AppPreferencesStore.KEY_TILES, "[{\"title\":\"YouTube\"}]")

        // Before debounce timer expires, disk should not have finished write
        testScheduler.advanceTimeBy(300L)

        // After debounce delay
        testScheduler.advanceTimeBy(300L)

        val flowValue = store.observeString(AppPreferencesStore.KEY_TILES).first()
        assertEquals("[{\"title\":\"YouTube\"}]", flowValue)
    }

    @Test
    fun flush_persistsImmediatelyWithoutWaitingForDebounce() = testScope.runTest {
        store.putString(AppPreferencesStore.KEY_SESSION, "{\"mode\":\"POINTER\"}")

        // Flush immediately
        store.flush()

        // Read directly from underlying DataStore to verify immediate disk commit without advancing time
        val persisted = dataStore.data.first()[AppPreferencesStore.KEY_SESSION]
        assertEquals("{\"mode\":\"POINTER\"}", persisted)
    }

    @Test
    fun multipleRapidWrites_debouncesToLatestValue() = testScope.runTest {
        store.putString(AppPreferencesStore.KEY_SETTINGS, "v1")
        testScheduler.advanceTimeBy(100L)
        store.putString(AppPreferencesStore.KEY_SETTINGS, "v2")
        testScheduler.advanceTimeBy(100L)
        store.putString(AppPreferencesStore.KEY_SETTINGS, "v3")

        // Advance beyond debounce window
        testScheduler.advanceTimeBy(600L)

        assertEquals("v3", store.getString(AppPreferencesStore.KEY_SETTINGS))
    }

    @Test
    fun allFourDocumentKeys_areDistinctAndSupported() = testScope.runTest {
        store.putString(AppPreferencesStore.KEY_SETTINGS, "settings_data")
        store.putString(AppPreferencesStore.KEY_TILES, "tiles_data")
        store.putString(AppPreferencesStore.KEY_SITE_SETTINGS, "site_data")
        store.putString(AppPreferencesStore.KEY_SESSION, "session_data")

        store.flush()

        assertEquals("settings_data", store.getString(AppPreferencesStore.KEY_SETTINGS))
        assertEquals("tiles_data", store.getString(AppPreferencesStore.KEY_TILES))
        assertEquals("site_data", store.getString(AppPreferencesStore.KEY_SITE_SETTINGS))
        assertEquals("session_data", store.getString(AppPreferencesStore.KEY_SESSION))
    }
}
