package com.sesbyte.sesnet.ui.settings

import com.sesbyte.sesnet.data.SettingsRepository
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
class AboutDialogTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeSettingsRepo: FakeSettingsRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeSettingsRepo = FakeSettingsRepository()
        viewModel = SettingsViewModel(
            settingsRepository = fakeSettingsRepo,
            versionName = "1.2.3"
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun aboutDialog_opensAndDismissesCorrectly() = runTest {
        assertFalse(viewModel.uiState.value.isAboutDialogOpen)

        viewModel.openAboutDialog()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isAboutDialogOpen)

        viewModel.dismissAboutDialog()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isAboutDialogOpen)
    }

    @Test
    fun knownLimitsDialog_opensAndDismissesCorrectly() = runTest {
        assertFalse(viewModel.uiState.value.isKnownLimitsOpen)

        viewModel.openKnownLimits()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isKnownLimitsOpen)

        viewModel.dismissKnownLimits()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isKnownLimitsOpen)
    }

    @Test
    fun uiState_carriesAccurateVersionName() = runTest {
        assertEquals("1.2.3", viewModel.uiState.value.versionName)
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val _settings = MutableStateFlow(Settings())
        override val settings: StateFlow<Settings> = _settings.asStateFlow()
        override val siteSettings: StateFlow<Map<String, SiteSettings>> = MutableStateFlow(emptyMap())

        override suspend fun updateSettings(transform: (Settings) -> Settings) {}
        override suspend fun updateSiteSettings(origin: String, transform: (SiteSettings) -> SiteSettings) {}
        override suspend fun clearSiteSettings(origin: String) {}
        override suspend fun clearAllSiteSettings() {}
        override fun getEffectiveSiteSettings(origin: String): SiteSettings = SiteSettings()
        override suspend fun flush() {}
    }
}
