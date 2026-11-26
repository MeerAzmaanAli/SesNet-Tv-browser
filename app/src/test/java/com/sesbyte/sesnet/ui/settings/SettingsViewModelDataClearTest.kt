package com.sesbyte.sesnet.ui.settings

import com.sesbyte.sesnet.browser.BrowserController
import com.sesbyte.sesnet.browser.BrowserDialog
import com.sesbyte.sesnet.browser.BrowserState
import com.sesbyte.sesnet.data.SettingsRepository
import com.sesbyte.sesnet.domain.SearchEngine
import com.sesbyte.sesnet.domain.Settings
import com.sesbyte.sesnet.domain.SiteSettings
import com.sesbyte.sesnet.domain.UserAgentMode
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelDataClearTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeSettingsRepo: FakeSettingsRepository
    private lateinit var fakeBrowserController: FakeBrowserController
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeSettingsRepo = FakeSettingsRepository()
        fakeBrowserController = FakeBrowserController()
        viewModel = SettingsViewModel(
            settingsRepository = fakeSettingsRepo,
            browserController = fakeBrowserController,
            currentOrigin = "https://example.com"
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun showClearDialogs_updatesStateCorrectly() = runTest {
        assertNull(viewModel.uiState.value.activeClearDialog)

        viewModel.showClearSiteDialog()
        assertEquals(ClearDialogType.CLEAR_SITE, viewModel.uiState.value.activeClearDialog)

        viewModel.dismissClearDialog()
        assertNull(viewModel.uiState.value.activeClearDialog)

        viewModel.showClearCacheDialog()
        assertEquals(ClearDialogType.CLEAR_CACHE, viewModel.uiState.value.activeClearDialog)

        viewModel.showClearAllDialog()
        assertEquals(ClearDialogType.CLEAR_ALL, viewModel.uiState.value.activeClearDialog)
    }

    @Test
    fun confirmClearSite_callsControllerAndDismisses() = runTest {
        viewModel.showClearSiteDialog()
        viewModel.confirmClearSite()
        advanceUntilIdle()

        assertEquals("https://example.com", fakeBrowserController.clearedOrigin)
        assertNull(viewModel.uiState.value.activeClearDialog)
        assertEquals("Cleared data for https://example.com", viewModel.uiState.value.statusMessage)
    }

    @Test
    fun confirmClearCache_callsControllerAndDismisses() = runTest {
        viewModel.showClearCacheDialog()
        viewModel.confirmClearCache()
        advanceUntilIdle()

        assertTrue(fakeBrowserController.cacheCleared)
        assertNull(viewModel.uiState.value.activeClearDialog)
        assertEquals("Browser cache cleared", viewModel.uiState.value.statusMessage)
    }

    @Test
    fun confirmClearAll_callsControllerAndDismisses() = runTest {
        viewModel.showClearAllDialog()
        viewModel.confirmClearAll()
        advanceUntilIdle()

        assertTrue(fakeBrowserController.allDataCleared)
        assertNull(viewModel.uiState.value.activeClearDialog)
        assertEquals("All browsing data cleared", viewModel.uiState.value.statusMessage)
    }

    private class FakeBrowserController : BrowserController {
        override val state: StateFlow<BrowserState> = MutableStateFlow(BrowserState()).asStateFlow()
        var clearedOrigin: String? = null
        var cacheCleared: Boolean = false
        var allDataCleared: Boolean = false

        override fun loadUrl(url: String) {}
        override fun goBack(): Boolean = false
        override fun goForward(): Boolean = false
        override fun reload() {}
        override fun stopLoading() {}
        override fun setZoom(zoomPercent: Int) {}
        override fun setUserAgentMode(mode: UserAgentMode) {}
        override fun setFullscreen(isFullscreen: Boolean) {}
        override fun restoreSession(url: String, zoomPercent: Int, mode: UserAgentMode) {}
        override fun onProgressChanged(newProgress: Int) {}
        override fun onReceivedTitle(title: String) {}
        override fun onPageStarted(url: String) {}
        override fun onPageFinished(url: String) {}
        override fun onReceivedError(error: String) {}
        override fun dismissActiveDialog() {}
        override fun onJsAlertRequested(message: String, result: android.webkit.JsResult) {}
        override fun onJsConfirmRequested(message: String, result: android.webkit.JsResult) {}
        override fun onJsPromptRequested(message: String, defaultValue: String, result: android.webkit.JsPromptResult) {}
        override fun onHttpAuthRequested(host: String, realm: String, handler: android.webkit.HttpAuthHandler) {}

        override fun clearSiteData(origin: String) {
            clearedOrigin = origin
        }

        override fun clearCache() {
            cacheCleared = true
        }

        override fun clearAllData() {
            allDataCleared = true
        }
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val _settings = MutableStateFlow(Settings())
        override val settings: StateFlow<Settings> = _settings.asStateFlow()
        override val siteSettings: StateFlow<Map<String, SiteSettings>> = MutableStateFlow(emptyMap())

        override suspend fun updateSettings(transform: (Settings) -> Settings) {
            _settings.value = transform(_settings.value)
        }
        override suspend fun updateSiteSettings(origin: String, transform: (SiteSettings) -> SiteSettings) {}
        override suspend fun clearSiteSettings(origin: String) {}
        override suspend fun clearAllSiteSettings() {}
        override fun getEffectiveSiteSettings(origin: String): SiteSettings = SiteSettings()
        override suspend fun flush() {}
    }
}
