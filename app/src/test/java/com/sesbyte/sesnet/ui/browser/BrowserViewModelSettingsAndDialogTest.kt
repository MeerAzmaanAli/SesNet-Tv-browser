package com.sesbyte.sesnet.ui.browser

import android.webkit.HttpAuthHandler
import android.webkit.JsPromptResult
import android.webkit.JsResult
import com.sesbyte.sesnet.browser.BrowserController
import com.sesbyte.sesnet.browser.BrowserDialog
import com.sesbyte.sesnet.browser.BrowserState
import com.sesbyte.sesnet.data.QuickAccessRepository
import com.sesbyte.sesnet.data.SettingsRepository
import com.sesbyte.sesnet.domain.QuickAccessItem
import com.sesbyte.sesnet.domain.Settings
import com.sesbyte.sesnet.domain.SiteSettings
import com.sesbyte.sesnet.domain.TileRules
import com.sesbyte.sesnet.domain.UserAgentMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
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

/**
 * Unit tests for [BrowserViewModel] zoom, user-agent mode, and dialog features
 * (T-6.4, T-6.5, T-6.6, FR-17, FR-18, HFR-25, HFR-27, HFR-28, NFR-A6).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BrowserViewModelSettingsAndDialogTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var fakeController: FakeTestBrowserController
    private lateinit var fakeSettingsRepo: FakeTestSettingsRepository
    private lateinit var fakeQuickAccessRepo: FakeTestQuickAccessRepository
    private lateinit var viewModel: BrowserViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeController = FakeTestBrowserController()
        fakeSettingsRepo = FakeTestSettingsRepository()
        fakeQuickAccessRepo = FakeTestQuickAccessRepository()

        viewModel = BrowserViewModel(
            browserController = fakeController,
            settingsRepository = fakeSettingsRepo,
            quickAccessRepository = fakeQuickAccessRepo,
            coroutineScope = testScope
        )
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun cycleZoom_persistsSiteSettingsPerOrigin() = runTest(testDispatcher) {
        viewModel.loadUrl("https://news.ycombinator.com/news")
        testScheduler.advanceUntilIdle()

        assertEquals(100, viewModel.uiState.value.zoom)

        viewModel.cycleZoom()
        testScheduler.advanceUntilIdle()

        assertEquals(125, viewModel.uiState.value.zoom)
        val persisted = fakeSettingsRepo.siteSettingsMap["https://news.ycombinator.com"]
        assertEquals(125, persisted?.zoomPercent)

        viewModel.cycleZoom()
        testScheduler.advanceUntilIdle()
        assertEquals(150, viewModel.uiState.value.zoom)
        assertEquals(150, fakeSettingsRepo.siteSettingsMap["https://news.ycombinator.com"]?.zoomPercent)
    }

    @Test
    fun cycleUserAgentMode_cyclesThroughModesAndPersistsAndReloads() = runTest(testDispatcher) {
        viewModel.loadUrl("https://example.com/page")
        testScheduler.advanceUntilIdle()

        assertEquals(UserAgentMode.AUTO, viewModel.uiState.value.userAgentMode)

        // AUTO -> TV
        fakeController.reloaded = false
        viewModel.cycleUserAgentMode()
        testScheduler.advanceUntilIdle()
        assertEquals(UserAgentMode.TV, viewModel.uiState.value.userAgentMode)
        assertEquals(UserAgentMode.TV, fakeSettingsRepo.siteSettingsMap["https://example.com"]?.userAgentMode)
        assertTrue(fakeController.reloaded)

        // TV -> DESKTOP
        fakeController.reloaded = false
        viewModel.cycleUserAgentMode()
        testScheduler.advanceUntilIdle()
        assertEquals(UserAgentMode.DESKTOP, viewModel.uiState.value.userAgentMode)
        assertEquals(UserAgentMode.DESKTOP, fakeSettingsRepo.siteSettingsMap["https://example.com"]?.userAgentMode)
        assertTrue(fakeController.reloaded)

        // DESKTOP -> MOBILE
        fakeController.reloaded = false
        viewModel.cycleUserAgentMode()
        testScheduler.advanceUntilIdle()
        assertEquals(UserAgentMode.MOBILE, viewModel.uiState.value.userAgentMode)
        assertEquals(UserAgentMode.MOBILE, fakeSettingsRepo.siteSettingsMap["https://example.com"]?.userAgentMode)
        assertTrue(fakeController.reloaded)

        // MOBILE -> AUTO
        fakeController.reloaded = false
        viewModel.cycleUserAgentMode()
        testScheduler.advanceUntilIdle()
        assertEquals(UserAgentMode.AUTO, viewModel.uiState.value.userAgentMode)
        assertEquals(UserAgentMode.AUTO, fakeSettingsRepo.siteSettingsMap["https://example.com"]?.userAgentMode)
        assertTrue(fakeController.reloaded)
    }

    @Test
    fun siteNavigation_loadsEffectiveSiteSettings() = runTest(testDispatcher) {
        fakeSettingsRepo.siteSettingsMap["https://tv.example.com"] = SiteSettings(
            zoomPercent = 175,
            userAgentMode = UserAgentMode.DESKTOP
        )

        fakeController.simulateNavigation("https://tv.example.com/app")
        testScheduler.advanceUntilIdle()

        assertEquals(175, viewModel.uiState.value.zoom)
        assertEquals(UserAgentMode.DESKTOP, viewModel.uiState.value.userAgentMode)
        assertEquals(175, fakeController.state.value.zoom)
        assertEquals(UserAgentMode.DESKTOP, fakeController.currentUserAgentMode)
    }

    @Test
    fun activeDialog_propagatesToUiStateAndDismisses() = runTest(testDispatcher) {
        assertNull(viewModel.uiState.value.activeDialog)

        val testDialog = BrowserDialog.Alert("Message") {}
        fakeController.setActiveDialog(testDialog)
        testScheduler.advanceUntilIdle()

        assertEquals(testDialog, viewModel.uiState.value.activeDialog)

        viewModel.dismissActiveDialog()
        testScheduler.advanceUntilIdle()

        assertTrue(fakeController.dismissedDialog)
        assertNull(viewModel.uiState.value.activeDialog)
    }

    private class FakeTestBrowserController : BrowserController {
        private val _state = MutableStateFlow(BrowserState())
        override val state: StateFlow<BrowserState> = _state.asStateFlow()

        var reloaded = false
        var dismissedDialog = false
        var currentUserAgentMode = UserAgentMode.AUTO

        override fun loadUrl(url: String) {
            _state.update { it.copy(url = url) }
        }

        fun simulateNavigation(url: String) {
            _state.update { it.copy(url = url) }
        }

        override fun goBack(): Boolean = false
        override fun goForward(): Boolean = false

        override fun reload() {
            reloaded = true
        }

        override fun stopLoading() {}

        override fun setZoom(zoomPercent: Int) {
            _state.update { it.copy(zoom = zoomPercent) }
        }

        override fun setUserAgentMode(mode: UserAgentMode) {
            currentUserAgentMode = mode
        }

        override fun clearSiteData(origin: String) {}
        override fun clearCache() {}
        override fun clearAllData() {}

        override fun restoreSession(url: String, zoomPercent: Int, mode: UserAgentMode) {}
        override fun onProgressChanged(newProgress: Int) {}
        override fun onReceivedTitle(title: String) {}
        override fun onPageStarted(url: String) {
            _state.update { it.copy(url = url) }
        }
        override fun onPageFinished(url: String) {}
        override fun onReceivedError(error: String) {}
        override fun setFullscreen(isFullscreen: Boolean) {}

        override fun dismissActiveDialog() {
            dismissedDialog = true
            _state.update { it.copy(activeDialog = null) }
        }

        override fun onJsAlertRequested(message: String, result: JsResult) {}
        override fun onJsConfirmRequested(message: String, result: JsResult) {}
        override fun onJsPromptRequested(message: String, defaultValue: String, result: JsPromptResult) {}
        override fun onHttpAuthRequested(host: String, realm: String, handler: HttpAuthHandler) {}

        fun setActiveDialog(dialog: BrowserDialog?) {
            _state.update { it.copy(activeDialog = dialog) }
        }
    }

    private class FakeTestSettingsRepository : SettingsRepository {
        private val _settings = MutableStateFlow(Settings(overlayTimeoutSec = 5))
        override val settings: StateFlow<Settings> = _settings.asStateFlow()

        val siteSettingsMap = mutableMapOf<String, SiteSettings>()
        private val _siteSettings = MutableStateFlow<Map<String, SiteSettings>>(emptyMap())
        override val siteSettings: StateFlow<Map<String, SiteSettings>> = _siteSettings.asStateFlow()

        override suspend fun updateSettings(transform: (Settings) -> Settings) {
            _settings.value = transform(_settings.value)
        }

        override suspend fun updateSiteSettings(origin: String, transform: (SiteSettings) -> SiteSettings) {
            val current = siteSettingsMap[origin] ?: SiteSettings()
            val updated = transform(current)
            siteSettingsMap[origin] = updated
            _siteSettings.value = siteSettingsMap.toMap()
        }

        override suspend fun clearSiteSettings(origin: String) {
            siteSettingsMap.remove(origin)
            _siteSettings.value = siteSettingsMap.toMap()
        }

        override suspend fun clearAllSiteSettings() {
            siteSettingsMap.clear()
            _siteSettings.value = emptyMap()
        }

        override fun getEffectiveSiteSettings(origin: String): SiteSettings {
            return siteSettingsMap[origin] ?: SiteSettings()
        }

        override suspend fun flush() {}
    }

    private class FakeTestQuickAccessRepository : QuickAccessRepository {
        private val _tiles = MutableStateFlow<List<QuickAccessItem>>(emptyList())
        override val tiles: StateFlow<List<QuickAccessItem>> = _tiles.asStateFlow()

        override suspend fun addTile(title: String, url: String): TileRules.ValidationResult =
            TileRules.ValidationResult.Valid

        override suspend fun updateTile(id: String, title: String, url: String): TileRules.ValidationResult =
            TileRules.ValidationResult.Valid

        override suspend fun removeTile(id: String): Boolean = true
        override suspend fun moveTile(fromIndex: Int, toIndex: Int): Boolean = true
        override fun findByOrigin(origin: String): QuickAccessItem? = null
        override suspend fun flush() {}
    }
}
