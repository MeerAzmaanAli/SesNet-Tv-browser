package com.sesbyte.sesnet.ui.settings

import com.sesbyte.sesnet.data.SettingsRepository
import com.sesbyte.sesnet.domain.CursorColor
import com.sesbyte.sesnet.domain.CursorSize
import com.sesbyte.sesnet.domain.SearchEngine
import com.sesbyte.sesnet.domain.Settings
import com.sesbyte.sesnet.domain.SiteSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeSettingsRepo: FakeSettingsRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeSettingsRepo = FakeSettingsRepository()
        viewModel = SettingsViewModel(fakeSettingsRepo)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_reflectsRepositoryValues() = runTest {
        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(SearchEngine.DUCK_DUCK_GO, state.searchEngine)
        assertEquals(CursorSize.MEDIUM, state.cursorSize)
        assertEquals(3, state.cursorSpeed)
        assertEquals(CursorColor.DEFAULT, state.cursorColor)
        assertTrue(state.accelerationOn)
        assertEquals(10, state.overlayTimeoutSec)
        assertEquals(100, state.defaultZoom)
        assertTrue(state.thirdPartyCookies)
        assertFalse(state.clearOnExit)
        assertFalse(state.reduceMotion)
        assertFalse(state.highContrast)
    }

    @Test
    fun setSearchEngine_updatesRepositoryAndState() = runTest {
        viewModel.setSearchEngine(SearchEngine.GOOGLE)
        advanceUntilIdle()

        assertEquals(SearchEngine.GOOGLE, viewModel.uiState.value.searchEngine)
        assertEquals(SearchEngine.GOOGLE, fakeSettingsRepo.settings.value.searchEngine)
    }

    @Test
    fun setCursorSize_updatesRepositoryAndState() = runTest {
        viewModel.setCursorSize(CursorSize.LARGE)
        advanceUntilIdle()

        assertEquals(CursorSize.LARGE, viewModel.uiState.value.cursorSize)
        assertEquals(CursorSize.LARGE, fakeSettingsRepo.settings.value.cursorSize)
    }

    @Test
    fun setCursorSpeed_clampsBetween1And5() = runTest {
        viewModel.setCursorSpeed(5)
        advanceUntilIdle()
        assertEquals(5, viewModel.uiState.value.cursorSpeed)

        viewModel.setCursorSpeed(10)
        advanceUntilIdle()
        assertEquals(5, viewModel.uiState.value.cursorSpeed)

        viewModel.setCursorSpeed(0)
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.cursorSpeed)
    }

    @Test
    fun setCursorColor_updatesRepositoryAndState() = runTest {
        viewModel.setCursorColor(CursorColor.HIGH_CONTRAST)
        advanceUntilIdle()

        assertEquals(CursorColor.HIGH_CONTRAST, viewModel.uiState.value.cursorColor)
        assertEquals(CursorColor.HIGH_CONTRAST, fakeSettingsRepo.settings.value.cursorColor)
    }

    @Test
    fun setAccelerationOn_updatesRepositoryAndState() = runTest {
        viewModel.setAccelerationOn(false)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.accelerationOn)
        assertFalse(fakeSettingsRepo.settings.value.accelerationOn)
    }

    @Test
    fun setOverlayTimeout_updatesRepositoryAndState() = runTest {
        viewModel.setOverlayTimeout(15)
        advanceUntilIdle()

        assertEquals(15, viewModel.uiState.value.overlayTimeoutSec)
        assertEquals(15, fakeSettingsRepo.settings.value.overlayTimeoutSec)
    }

    @Test
    fun setDefaultZoom_clampsBetween50And300() = runTest {
        viewModel.setDefaultZoom(150)
        advanceUntilIdle()
        assertEquals(150, viewModel.uiState.value.defaultZoom)

        viewModel.setDefaultZoom(400)
        advanceUntilIdle()
        assertEquals(300, viewModel.uiState.value.defaultZoom)

        viewModel.setDefaultZoom(25)
        advanceUntilIdle()
        assertEquals(50, viewModel.uiState.value.defaultZoom)
    }

    @Test
    fun setThirdPartyCookies_updatesRepositoryAndState() = runTest {
        viewModel.setThirdPartyCookies(false)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.thirdPartyCookies)
        assertFalse(fakeSettingsRepo.settings.value.thirdPartyCookies)
    }

    @Test
    fun setClearOnExit_updatesRepositoryAndState() = runTest {
        viewModel.setClearOnExit(true)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.clearOnExit)
        assertTrue(fakeSettingsRepo.settings.value.clearOnExit)
    }

    @Test
    fun setReduceMotion_updatesRepositoryAndState() = runTest {
        viewModel.setReduceMotion(true)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.reduceMotion)
        assertTrue(fakeSettingsRepo.settings.value.reduceMotion)
    }

    @Test
    fun setHighContrast_updatesRepositoryAndState() = runTest {
        viewModel.setHighContrast(true)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.highContrast)
        assertTrue(fakeSettingsRepo.settings.value.highContrast)
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val _settings = MutableStateFlow(Settings())
        override val settings: StateFlow<Settings> = _settings.asStateFlow()

        private val _siteSettings = MutableStateFlow<Map<String, SiteSettings>>(emptyMap())
        override val siteSettings: StateFlow<Map<String, SiteSettings>> = _siteSettings.asStateFlow()

        override suspend fun updateSettings(transform: (Settings) -> Settings) {
            _settings.value = transform(_settings.value)
        }

        override suspend fun updateSiteSettings(origin: String, transform: (SiteSettings) -> SiteSettings) {
            val current = _siteSettings.value.toMutableMap()
            val existing = current[origin] ?: SiteSettings()
            current[origin] = transform(existing)
            _siteSettings.value = current
        }

        override suspend fun clearSiteSettings(origin: String) {
            val current = _siteSettings.value.toMutableMap()
            current.remove(origin)
            _siteSettings.value = current
        }

        override suspend fun clearAllSiteSettings() {
            _siteSettings.value = emptyMap()
        }

        override fun getEffectiveSiteSettings(origin: String): SiteSettings {
            return _siteSettings.value[origin] ?: SiteSettings()
        }

        override suspend fun flush() {}
    }
}
