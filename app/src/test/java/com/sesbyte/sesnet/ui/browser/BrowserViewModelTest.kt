package com.sesbyte.sesnet.ui.browser

import com.sesbyte.sesnet.browser.DefaultBrowserController
import com.sesbyte.sesnet.data.QuickAccessRepository
import com.sesbyte.sesnet.data.SettingsRepository
import com.sesbyte.sesnet.domain.QuickAccessItem
import com.sesbyte.sesnet.domain.SearchEngine
import com.sesbyte.sesnet.domain.Settings
import com.sesbyte.sesnet.domain.SiteSettings
import com.sesbyte.sesnet.domain.TileRules
import com.sesbyte.sesnet.input.InputMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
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

/**
 * Unit tests for [BrowserViewModel] (FR-05, FR-08, FR-09, HFR-12, Section 4.5).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BrowserViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var controller: DefaultBrowserController
    private lateinit var fakeQuickAccessRepo: FakeQuickAccessRepository
    private lateinit var fakeSettingsRepo: FakeSettingsRepository
    private lateinit var viewModel: BrowserViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        controller = DefaultBrowserController(
            webViewHolder = null,
            webViewProvider = { null }
        )
        fakeQuickAccessRepo = FakeQuickAccessRepository()
        fakeSettingsRepo = FakeSettingsRepository()
        viewModel = BrowserViewModel(
            browserController = controller,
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
    fun initialState_defaultsAreCorrect() {
        val state = viewModel.uiState.value
        assertEquals("", state.currentUrl)
        assertEquals("", state.title)
        assertEquals(0, state.progress)
        assertFalse(state.isLoading)
        assertFalse(state.isSecure)
        assertFalse(state.canGoBack)
        assertFalse(state.canGoForward)
        assertEquals(InputMode.POINTER, state.inputMode)
        assertFalse(state.isOverlayVisible)
        assertFalse(state.isFullscreenVideo)
        assertNull(state.errorMessage)
        assertEquals(100, state.zoom)
        assertFalse(state.isCurrentPageInQuickAccess)
    }

    @Test
    fun loadUrl_delegatesToControllerAndUpdatesState() = runTest(testDispatcher) {
        viewModel.loadUrl("https://example.com/tv")
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("https://example.com/tv", state.currentUrl)
        assertTrue(state.isLoading)
        assertTrue(state.isSecure)
    }

    @Test
    fun controllerProgressUpdates_propagateToUiState() = runTest(testDispatcher) {
        controller.onProgressChanged(75)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(75, state.progress)
        assertTrue(state.isLoading)
    }

    @Test
    fun controllerTitleUpdates_propagateToUiState() = runTest(testDispatcher) {
        controller.onReceivedTitle("Example TV Domain")
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Example TV Domain", state.title)
    }

    @Test
    fun controllerErrorUpdates_propagateToUiState() = runTest(testDispatcher) {
        controller.onReceivedError("ERR_CONNECTION_REFUSED")
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("ERR_CONNECTION_REFUSED", state.errorMessage)
        assertFalse(state.isLoading)
    }

    @Test
    fun toggleOverlay_switchesOverlayVisibility() {
        assertFalse(viewModel.uiState.value.isOverlayVisible)

        viewModel.toggleOverlay()
        assertTrue(viewModel.uiState.value.isOverlayVisible)

        viewModel.toggleOverlay()
        assertFalse(viewModel.uiState.value.isOverlayVisible)

        viewModel.setOverlayVisible(true)
        assertTrue(viewModel.uiState.value.isOverlayVisible)
    }

    @Test
    fun setInputMode_and_toggleInputMode_workCorrectly() {
        assertEquals(InputMode.POINTER, viewModel.uiState.value.inputMode)

        viewModel.toggleInputMode()
        assertEquals(InputMode.FOCUS, viewModel.uiState.value.inputMode)

        viewModel.toggleInputMode()
        assertEquals(InputMode.POINTER, viewModel.uiState.value.inputMode)

        viewModel.setInputMode(InputMode.FOCUS)
        assertEquals(InputMode.FOCUS, viewModel.uiState.value.inputMode)
    }

    @Test
    fun fullscreenChange_updatesState() = runTest(testDispatcher) {
        controller.setFullscreen(true)
        testScheduler.advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isFullscreenVideo)

        controller.setFullscreen(false)
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isFullscreenVideo)
    }

    @Test
    fun addCurrentPageToQuickAccess_addsTileAndUpdatesState() = runTest(testDispatcher) {
        viewModel.loadUrl("https://en.wikipedia.org")
        controller.onReceivedTitle("Wikipedia")
        testScheduler.advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isCurrentPageInQuickAccess)

        viewModel.addCurrentPageToQuickAccess()
        testScheduler.advanceUntilIdle()

        assertEquals("Wikipedia", fakeQuickAccessRepo.lastAddedTitle)
        assertEquals("https://en.wikipedia.org", fakeQuickAccessRepo.lastAddedUrl)
        assertTrue(viewModel.uiState.value.isCurrentPageInQuickAccess)
    }

    @Test
    fun addCurrentPageToQuickAccess_ignoresBlankUrl() = runTest(testDispatcher) {
        viewModel.addCurrentPageToQuickAccess()
        testScheduler.advanceUntilIdle()

        assertNull(fakeQuickAccessRepo.lastAddedTitle)
        assertFalse(viewModel.uiState.value.isCurrentPageInQuickAccess)
    }

    @Test
    fun cycleZoom_updatesZoomLevel() = runTest(testDispatcher) {
        assertEquals(100, viewModel.uiState.value.zoom)

        viewModel.cycleZoom()
        testScheduler.advanceUntilIdle()
        assertEquals(125, viewModel.uiState.value.zoom)

        viewModel.cycleZoom()
        testScheduler.advanceUntilIdle()
        assertEquals(150, viewModel.uiState.value.zoom)
    }

    @Test
    fun onUrlSubmitted_resolvesUrlAndHidesOverlay() = runTest(testDispatcher) {
        viewModel.setOverlayVisible(true)
        assertTrue(viewModel.uiState.value.isOverlayVisible)

        viewModel.onUrlSubmitted("duckduckgo.com")
        testScheduler.advanceUntilIdle()

        assertEquals("https://duckduckgo.com", viewModel.uiState.value.currentUrl)
        assertFalse(viewModel.uiState.value.isOverlayVisible)
    }

    @Test
    fun overlayTimeout_autoHidesOverlayAfterDelay() = runTest(testDispatcher) {
        viewModel.setOverlayVisible(true)
        assertTrue(viewModel.uiState.value.isOverlayVisible)

        testScheduler.advanceTimeBy(3000)
        assertTrue(viewModel.uiState.value.isOverlayVisible)

        testScheduler.advanceTimeBy(2500)
        assertFalse(viewModel.uiState.value.isOverlayVisible)
    }

    @Test
    fun overlayTimeout_resetsOnUserInteraction() = runTest(testDispatcher) {
        viewModel.setOverlayVisible(true)
        assertTrue(viewModel.uiState.value.isOverlayVisible)

        testScheduler.advanceTimeBy(3000)
        viewModel.userInteracted()

        testScheduler.advanceTimeBy(3000)
        assertTrue(viewModel.uiState.value.isOverlayVisible)

        testScheduler.advanceTimeBy(2500)
        assertFalse(viewModel.uiState.value.isOverlayVisible)
    }

    @Test
    fun keepOverlayActive_preventsAutoHideWhileHoverLocked() = runTest(testDispatcher) {
        viewModel.keepOverlayActive(true)
        assertTrue(viewModel.uiState.value.isOverlayVisible)

        testScheduler.advanceTimeBy(10000)
        assertTrue(viewModel.uiState.value.isOverlayVisible)

        viewModel.keepOverlayActive(false)
        testScheduler.advanceTimeBy(3000)
        assertTrue(viewModel.uiState.value.isOverlayVisible)
        testScheduler.advanceTimeBy(2500)
        assertFalse(viewModel.uiState.value.isOverlayVisible)
    }

    private class FakeQuickAccessRepository : QuickAccessRepository {
        private val _tiles = MutableStateFlow<List<QuickAccessItem>>(emptyList())
        override val tiles: StateFlow<List<QuickAccessItem>> = _tiles.asStateFlow()
        var lastAddedTitle: String? = null
        var lastAddedUrl: String? = null

        override suspend fun addTile(title: String, url: String): TileRules.ValidationResult {
            lastAddedTitle = title; lastAddedUrl = url
            _tiles.value = _tiles.value + QuickAccessItem("id-${System.currentTimeMillis()}", title, url, url, 0L)
            return TileRules.ValidationResult.Valid
        }
        override suspend fun updateTile(id: String, title: String, url: String) = TileRules.ValidationResult.Valid
        override suspend fun removeTile(id: String) = true
        override suspend fun moveTile(fromIndex: Int, toIndex: Int) = true
        override fun findByOrigin(origin: String): QuickAccessItem? = null
        override suspend fun flush() {}
    }

    private class FakeSettingsRepository : SettingsRepository {
        private val _settings = MutableStateFlow(Settings(overlayTimeoutSec = 5))
        override val settings: StateFlow<Settings> = _settings.asStateFlow()
        override val siteSettings: StateFlow<Map<String, SiteSettings>> = MutableStateFlow(emptyMap())
        override suspend fun updateSettings(transform: (Settings) -> Settings) { _settings.value = transform(_settings.value) }
        override suspend fun updateSiteSettings(origin: String, transform: (SiteSettings) -> SiteSettings) {}
        override suspend fun clearSiteSettings(origin: String) {}
        override suspend fun clearAllSiteSettings() {}
        override fun getEffectiveSiteSettings(origin: String) = SiteSettings()
        override suspend fun flush() {}
    }
}
