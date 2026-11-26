package com.sesbyte.sesnet.browser

import com.sesbyte.sesnet.data.SessionRepository
import com.sesbyte.sesnet.domain.SessionState
import com.sesbyte.sesnet.ui.browser.BrowserViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for Home navigation cleanup and history stack clearing.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeNavigationCleanupTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)
    private lateinit var controller: DefaultBrowserController

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        controller = DefaultBrowserController(
            webViewHolder = null,
            webViewProvider = { null }
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun clearOnHome_resetsBrowserStateAndClearsHistory() {
        controller.loadUrl("https://website-1.com")
        controller.onPageFinished("https://website-1.com")
        assertEquals("https://website-1.com", controller.state.value.url)

        // User navigates back to Home
        controller.clearOnHome()

        val stateOnHome = controller.state.value
        assertNull(stateOnHome.url)
        assertFalse(stateOnHome.canGoBack)
        assertFalse(stateOnHome.canGoForward)
        assertFalse(stateOnHome.isLoading)
        assertEquals(0, stateOnHome.progress)

        // User now searches a new URL
        controller.loadUrl("https://website-2.com")
        assertFalse(controller.state.value.canGoBack)

        controller.onPageFinished("https://website-2.com")
        assertFalse(controller.state.value.canGoBack)
    }

    @Test
    fun browserViewModel_cleanUpOnHome_clearsUiStateAndSession() {
        val sessionFlow = MutableStateFlow(SessionState(lastUrl = "https://website-1.com"))
        val fakeSessionRepo = object : SessionRepository {
            override val session: StateFlow<SessionState> = sessionFlow
            override suspend fun updateSession(lastUrl: String?, mode: String, zoom: Int) {
                sessionFlow.value = SessionState(lastUrl = lastUrl, mode = mode, zoom = zoom)
            }
            override suspend fun clearSession() {
                sessionFlow.value = SessionState(lastUrl = null)
            }
            override suspend fun flush() {}
        }

        val viewModel = BrowserViewModel(
            browserController = controller,
            sessionRepository = fakeSessionRepo,
            coroutineScope = testScope
        )

        viewModel.loadUrl("https://website-1.com")
        testScope.advanceUntilIdle()
        assertEquals("https://website-1.com", viewModel.uiState.value.currentUrl)

        viewModel.cleanUpOnHome()
        testScope.advanceUntilIdle()

        assertEquals("", viewModel.uiState.value.currentUrl)
        assertFalse(viewModel.uiState.value.canGoBack)
        assertNull(sessionFlow.value.lastUrl)
    }
}
