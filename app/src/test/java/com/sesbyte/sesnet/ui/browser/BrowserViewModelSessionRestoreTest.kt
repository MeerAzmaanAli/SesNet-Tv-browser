package com.sesbyte.sesnet.ui.browser

import com.sesbyte.sesnet.browser.DefaultBrowserController
import com.sesbyte.sesnet.data.SessionRepository
import com.sesbyte.sesnet.domain.SessionState
import com.sesbyte.sesnet.input.InputMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for session restoration and persistence across process death (T-6.11, HFR-02).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BrowserViewModelSessionRestoreTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private lateinit var controller: DefaultBrowserController
    private lateinit var fakeSessionRepo: FakeSessionRepository
    private lateinit var viewModel: BrowserViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        controller = DefaultBrowserController(
            webViewHolder = null,
            webViewProvider = { null }
        )
        fakeSessionRepo = FakeSessionRepository()
        viewModel = BrowserViewModel(
            browserController = controller,
            sessionRepository = fakeSessionRepo,
            coroutineScope = testScope
        )
        testDispatcher.scheduler.advanceUntilIdle()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun restoreSession_updatesUiStateAndController() = runTest(testDispatcher) {
        viewModel.restoreSession(
            url = "https://example.com/saved",
            zoom = 150,
            mode = "FOCUS"
        )
        testScheduler.advanceUntilIdle()

        assertEquals("https://example.com/saved", viewModel.uiState.value.currentUrl)
        assertEquals(150, viewModel.uiState.value.zoom)
        assertEquals(InputMode.FOCUS, viewModel.uiState.value.inputMode)
        assertEquals("https://example.com/saved", controller.state.value.url)
        assertEquals(150, controller.state.value.zoom)
    }

    @Test
    fun pageNavigation_persistsSessionStateToRepository() = runTest(testDispatcher) {
        viewModel.setInputMode(InputMode.FOCUS)
        viewModel.loadUrl("https://en.wikipedia.org/wiki/Main_Page")
        testScheduler.advanceUntilIdle()

        assertEquals("https://en.wikipedia.org/wiki/Main_Page", fakeSessionRepo.lastSavedUrl)
        assertEquals(100, fakeSessionRepo.lastSavedZoom)
        assertEquals("FOCUS", fakeSessionRepo.lastSavedMode)
    }

    @Test
    fun clearSessionOnHome_setsSessionUrlToNull() = runTest(testDispatcher) {
        viewModel.loadUrl("https://en.wikipedia.org")
        testScheduler.advanceUntilIdle()
        assertEquals("https://en.wikipedia.org", fakeSessionRepo.lastSavedUrl)

        viewModel.clearSession()
        testScheduler.advanceUntilIdle()
        assertNull(fakeSessionRepo.lastSavedUrl)
    }

    private class FakeSessionRepository : SessionRepository {
        private val _session = MutableStateFlow(SessionState())
        override val session: StateFlow<SessionState> = _session.asStateFlow()

        var lastSavedUrl: String? = null
        var lastSavedMode: String = "POINTER"
        var lastSavedZoom: Int = 100

        override suspend fun updateSession(lastUrl: String?, mode: String, zoom: Int) {
            lastSavedUrl = lastUrl
            lastSavedMode = mode
            lastSavedZoom = zoom
            _session.value = SessionState(
                lastUrl = lastUrl,
                mode = mode,
                zoom = zoom
            )
        }

        override suspend fun clearSession() {
            lastSavedUrl = null
            _session.value = SessionState()
        }

        override suspend fun flush() {}
    }
}
