package com.sesbyte.sesnet.ui.browser

import com.sesbyte.sesnet.browser.BrowserController
import com.sesbyte.sesnet.browser.BrowserState
import com.sesbyte.sesnet.data.QuickAccessRepository
import com.sesbyte.sesnet.data.SessionRepository
import com.sesbyte.sesnet.data.SettingsRepository
import com.sesbyte.sesnet.domain.QuickAccessItem
import com.sesbyte.sesnet.domain.SessionState
import com.sesbyte.sesnet.domain.Settings
import com.sesbyte.sesnet.domain.SiteSettings
import com.sesbyte.sesnet.domain.UserAgentMode
import com.sesbyte.sesnet.input.InputMode
import com.sesbyte.sesnet.platform.AppLauncher
import com.sesbyte.sesnet.platform.NativeAppInfo
import com.sesbyte.sesnet.platform.SpeechInput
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BrowserViewModelFirstRunAndLegendTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeSettingsRepo: FakeSettingsRepository
    private lateinit var fakeBrowserController: FakeBrowserController
    private lateinit var fakeQuickAccessRepo: FakeQuickAccessRepository
    private lateinit var fakeSpeechInput: FakeSpeechInput
    private lateinit var fakeAppLauncher: FakeAppLauncher
    private lateinit var fakeSessionRepo: FakeSessionRepository
    private lateinit var viewModel: BrowserViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeSettingsRepo = FakeSettingsRepository()
        fakeBrowserController = FakeBrowserController()
        fakeQuickAccessRepo = FakeQuickAccessRepository()
        fakeSpeechInput = FakeSpeechInput()
        fakeAppLauncher = FakeAppLauncher()
        fakeSessionRepo = FakeSessionRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() {
        viewModel = BrowserViewModel(
            browserController = fakeBrowserController,
            settingsRepository = fakeSettingsRepo,
            quickAccessRepository = fakeQuickAccessRepo,
            speechInput = fakeSpeechInput,
            appLauncher = fakeAppLauncher,
            sessionRepository = fakeSessionRepo
        )
    }

    @Test
    fun initialLaunch_whenFirstRunHintNotShown_showsFirstRunHint() = runTest {
        fakeSettingsRepo.setFirstRunHintShown(false)
        createViewModel()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showFirstRunHint)

        viewModel.dismissFirstRunHint()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showFirstRunHint)
        assertTrue(fakeSettingsRepo.settings.value.firstRunHintShown)
    }

    @Test
    fun initialLaunch_whenFirstRunHintAlreadyShown_doesNotShowHint() = runTest {
        fakeSettingsRepo.setFirstRunHintShown(true)
        createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.showFirstRunHint)
    }

    @Test
    fun keyLegend_opensAndDismissesCorrectly() = runTest {
        createViewModel()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isKeyLegendOpen)

        viewModel.showKeyLegend()
        assertTrue(viewModel.uiState.value.isKeyLegendOpen)

        viewModel.dismissKeyLegend()
        assertFalse(viewModel.uiState.value.isKeyLegendOpen)
    }

    @Test
    fun toggleInputMode_setsModeIndicatorMessage() = runTest {
        createViewModel()
        advanceUntilIdle()

        assertEquals(InputMode.POINTER, viewModel.uiState.value.inputMode)
        assertNull(viewModel.uiState.value.modeIndicatorMessage)

        viewModel.toggleInputMode()
        assertEquals(InputMode.FOCUS, viewModel.uiState.value.inputMode)
        assertEquals("Focus mode: D-pad moves between links", viewModel.uiState.value.modeIndicatorMessage)

        viewModel.toggleInputMode()
        assertEquals(InputMode.POINTER, viewModel.uiState.value.inputMode)
        assertEquals("Pointer mode: D-pad moves cursor", viewModel.uiState.value.modeIndicatorMessage)

        viewModel.clearModeIndicatorMessage()
        assertNull(viewModel.uiState.value.modeIndicatorMessage)
    }

    private class FakeBrowserController : BrowserController {
        override val state: StateFlow<BrowserState> = MutableStateFlow(BrowserState()).asStateFlow()
        override fun loadUrl(url: String) {}
        override fun goBack(): Boolean = false
        override fun goForward(): Boolean = false
        override fun reload() {}
        override fun stopLoading() {}
        override fun setZoom(zoomPercent: Int) {}
        override fun setUserAgentMode(mode: UserAgentMode) {}
        override fun setFullscreen(isFullscreen: Boolean) {}
        override fun restoreSession(url: String, zoomPercent: Int, mode: UserAgentMode) {}
        override fun clearSiteData(origin: String) {}
        override fun clearCache() {}
        override fun clearAllData() {}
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
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val _settings = MutableStateFlow(Settings(firstRunHintShown = false))
        override val settings: StateFlow<Settings> = _settings.asStateFlow()
        override val siteSettings: StateFlow<Map<String, SiteSettings>> = MutableStateFlow(emptyMap())

        fun setFirstRunHintShown(shown: Boolean) {
            _settings.value = _settings.value.copy(firstRunHintShown = shown)
        }

        override suspend fun updateSettings(transform: (Settings) -> Settings) {
            _settings.value = transform(_settings.value)
        }
        override suspend fun updateSiteSettings(origin: String, transform: (SiteSettings) -> SiteSettings) {}
        override suspend fun clearSiteSettings(origin: String) {}
        override suspend fun clearAllSiteSettings() {}
        override fun getEffectiveSiteSettings(origin: String): SiteSettings = SiteSettings()
        override suspend fun flush() {}
    }

    private class FakeQuickAccessRepository : QuickAccessRepository {
        override val tiles: StateFlow<List<QuickAccessItem>> = MutableStateFlow(emptyList())
        override suspend fun addTile(title: String, url: String) = com.sesbyte.sesnet.domain.TileRules.ValidationResult.Valid
        override suspend fun updateTile(id: String, title: String, url: String) = com.sesbyte.sesnet.domain.TileRules.ValidationResult.Valid
        override suspend fun removeTile(id: String): Boolean = true
        override suspend fun moveTile(fromIndex: Int, toIndex: Int): Boolean = true
        override fun findByOrigin(origin: String): QuickAccessItem? = null
        override suspend fun flush() {}
    }

    private class FakeSpeechInput : SpeechInput {
        override val isAvailable: Boolean = true
        override fun startListening(onResult: (String) -> Unit, onError: (String) -> Unit) {}
        override fun stopListening() {}
        override fun destroy() {}
    }

    private class FakeAppLauncher : AppLauncher {
        override fun getNativeAppForUrl(url: String): NativeAppInfo? = null
        override fun launchApp(packageName: String, url: String?): Boolean = false
    }

    private class FakeSessionRepository : SessionRepository {
        private val _session = MutableStateFlow(SessionState())
        override val session: StateFlow<SessionState> = _session.asStateFlow()
        override suspend fun updateSession(lastUrl: String?, mode: String, zoom: Int) {}
        override suspend fun clearSession() {}
        override suspend fun flush() {}
    }
}
