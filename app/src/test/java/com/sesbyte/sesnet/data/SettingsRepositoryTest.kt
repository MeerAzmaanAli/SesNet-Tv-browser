package com.sesbyte.sesnet.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.sesbyte.sesnet.domain.CursorSize
import com.sesbyte.sesnet.domain.SearchEngine
import com.sesbyte.sesnet.domain.UserAgentMode
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Unit tests for SettingsRepository operations and per-origin overrides (FR-17 to FR-20).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var store: AppPreferencesStore
    private lateinit var repository: DefaultSettingsRepository

    @Before
    fun setUp() {
        val file = tempFolder.newFile("test_settings.preferences_pb")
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
        repository = DefaultSettingsRepository(
            store = store,
            scope = testScope
        )
    }

    @Test
    fun defaultSettings_loadedCleanly() = testScope.runTest {
        val current = repository.settings.value
        assertEquals(SearchEngine.DUCK_DUCK_GO, current.searchEngine)
        assertEquals(CursorSize.MEDIUM, current.cursorSize)
        assertEquals(3, current.cursorSpeed)
        assertTrue(current.thirdPartyCookies)
        assertFalse(current.clearOnExit)
    }

    @Test
    fun updateSettings_transformsAndEmitsNewValue() = testScope.runTest {
        repository.updateSettings { it.copy(searchEngine = SearchEngine.GOOGLE, cursorSpeed = 5) }
        advanceUntilIdle()

        val updated = repository.settings.value
        assertEquals(SearchEngine.GOOGLE, updated.searchEngine)
        assertEquals(5, updated.cursorSpeed)
    }

    @Test
    fun siteSettings_effectiveFallbackToBuiltinProfile() = testScope.runTest {
        // YouTube builtin default is TV mode
        val youtubeSettings = repository.getEffectiveSiteSettings("https://www.youtube.com")
        assertEquals(UserAgentMode.TV, youtubeSettings.userAgentMode)
        assertEquals(100, youtubeSettings.zoomPercent)

        // Wikipedia builtin default is 120% zoom
        val wikiSettings = repository.getEffectiveSiteSettings("https://en.wikipedia.org")
        assertEquals(120, wikiSettings.zoomPercent)
    }

    @Test
    fun updateSiteSettings_overridesBuiltinProfile() = testScope.runTest {
        repository.updateSiteSettings("https://www.youtube.com") {
            it.copy(userAgentMode = UserAgentMode.DESKTOP, zoomPercent = 150)
        }
        advanceUntilIdle()

        val effective = repository.getEffectiveSiteSettings("https://www.youtube.com")
        assertEquals(UserAgentMode.DESKTOP, effective.userAgentMode)
        assertEquals(150, effective.zoomPercent)
    }

    @Test
    fun clearSiteSettings_revertsToBuiltinProfile() = testScope.runTest {
        repository.updateSiteSettings("https://www.youtube.com") {
            it.copy(userAgentMode = UserAgentMode.MOBILE)
        }
        advanceUntilIdle()
        assertEquals(UserAgentMode.MOBILE, repository.getEffectiveSiteSettings("https://www.youtube.com").userAgentMode)

        repository.clearSiteSettings("https://www.youtube.com")
        advanceUntilIdle()

        // Reverted to TV mode from compatibility profile
        assertEquals(UserAgentMode.TV, repository.getEffectiveSiteSettings("https://www.youtube.com").userAgentMode)
    }

    @Test
    fun flush_executesWithoutError() = testScope.runTest {
        repository.updateSettings { it.copy(clearOnExit = true) }
        repository.flush()
        advanceUntilIdle()
        assertTrue(repository.settings.value.clearOnExit)
    }
}
