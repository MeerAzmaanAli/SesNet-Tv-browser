package com.sesbyte.sesnet.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Unit tests for SessionRepository state survival and operations (HFR-02).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SessionRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var store: AppPreferencesStore
    private lateinit var repository: DefaultSessionRepository

    @Before
    fun setUp() {
        val file = tempFolder.newFile("test_session.preferences_pb")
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
        repository = DefaultSessionRepository(
            store = store,
            scope = testScope
        )
    }

    @Test
    fun defaultSession_initializesToEmpty() = testScope.runTest {
        val state = repository.session.value
        assertNull(state.lastUrl)
        assertEquals("POINTER", state.mode)
        assertEquals(100, state.zoom)
    }

    @Test
    fun updateSession_updatesStateAndPersists() = testScope.runTest {
        repository.updateSession(
            lastUrl = "https://en.wikipedia.org/wiki/Android_TV",
            mode = "FOCUS",
            zoom = 125
        )
        advanceUntilIdle()

        val state = repository.session.value
        assertEquals("https://en.wikipedia.org/wiki/Android_TV", state.lastUrl)
        assertEquals("FOCUS", state.mode)
        assertEquals(125, state.zoom)
    }

    @Test
    fun clearSession_resetsToDefaultValues() = testScope.runTest {
        repository.updateSession("https://example.com", "FOCUS", 150)
        advanceUntilIdle()

        repository.clearSession()
        advanceUntilIdle()

        val reset = repository.session.value
        assertNull(reset.lastUrl)
        assertEquals("POINTER", reset.mode)
        assertEquals(100, reset.zoom)
    }

    @Test
    fun flush_persistsCleanly() = testScope.runTest {
        repository.updateSession("https://github.com", "POINTER", 110)
        repository.flush()
        advanceUntilIdle()

        assertEquals("https://github.com", repository.session.value.lastUrl)
    }
}
