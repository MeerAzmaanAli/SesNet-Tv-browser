package com.sesbyte.sesnet.browser

import com.sesbyte.sesnet.domain.UserAgentMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [DefaultBrowserController] and [BrowserState] (FR-10, Section 4.5).
 */
class BrowserControllerTest {

    private lateinit var controller: DefaultBrowserController

    @Before
    fun setUp() {
        controller = DefaultBrowserController(
            webViewHolder = null,
            webViewProvider = { null }
        )
    }

    @Test
    fun initialState_hasSensibleDefaults() {
        val state = controller.state.value
        assertNull(state.url)
        assertNull(state.title)
        assertEquals(0, state.progress)
        assertFalse(state.canGoBack)
        assertFalse(state.canGoForward)
        assertFalse(state.isLoading)
        assertFalse(state.isSecure)
        assertNull(state.error)
        assertFalse(state.isFullscreen)
        assertEquals(100, state.zoom)
    }

    @Test
    fun loadUrl_updatesStateToLoadingAndDetectsHttps() {
        controller.loadUrl("https://example.com/test")

        val state = controller.state.value
        assertEquals("https://example.com/test", state.url)
        assertTrue(state.isLoading)
        assertEquals(0, state.progress)
        assertTrue(state.isSecure)
        assertNull(state.error)
    }

    @Test
    fun loadUrl_httpMarksInsecure() {
        controller.loadUrl("http://insecure.example.com")

        val state = controller.state.value
        assertEquals("http://insecure.example.com", state.url)
        assertFalse(state.isSecure)
    }

    @Test
    fun onReceivedTitle_updatesState() {
        controller.onReceivedTitle("Example Domain")
        assertEquals("Example Domain", controller.state.value.title)
    }

    @Test
    fun onPageFinished_marksLoadingFalseAndProgressHundred() {
        controller.loadUrl("https://example.com")
        assertTrue(controller.state.value.isLoading)

        controller.onPageFinished("https://example.com")
        assertFalse(controller.state.value.isLoading)
        assertEquals(100, controller.state.value.progress)
    }

    @Test
    fun onReceivedError_recordsErrorAndStopsLoading() {
        controller.loadUrl("https://broken.example.com")
        controller.onReceivedError("ERR_NAME_NOT_RESOLVED")

        val state = controller.state.value
        assertEquals("ERR_NAME_NOT_RESOLVED", state.error)
        assertFalse(state.isLoading)
    }

    @Test
    fun setFullscreen_togglesFullscreenState() {
        assertFalse(controller.state.value.isFullscreen)
        controller.setFullscreen(true)
        assertTrue(controller.state.value.isFullscreen)
        controller.setFullscreen(false)
        assertFalse(controller.state.value.isFullscreen)
    }

    @Test
    fun setZoom_clampsBetween50And300() {
        // Below min clamp
        controller.setZoom(20)
        assertEquals(50, controller.state.value.zoom)

        // Above max clamp
        controller.setZoom(450)
        assertEquals(300, controller.state.value.zoom)

        // Valid mid range
        controller.setZoom(175)
        assertEquals(175, controller.state.value.zoom)
    }

    @Test
    fun stopLoading_marksLoadingFalse() {
        controller.loadUrl("https://example.com")
        assertTrue(controller.state.value.isLoading)

        controller.stopLoading()
        assertFalse(controller.state.value.isLoading)
    }

    @Test
    fun onProgressChanged_throttlesProgressUpdates() {
        controller.loadUrl("https://example.com")

        // Progress 3% from 0% is < 5% delta, so throttled
        controller.onProgressChanged(3)
        assertEquals(0, controller.state.value.progress)

        // Progress 10% is >= 5% delta, so emitted
        controller.onProgressChanged(10)
        assertEquals(10, controller.state.value.progress)
        assertTrue(controller.state.value.isLoading)

        // Progress 100% emits immediately and isLoading becomes false
        controller.onProgressChanged(100)
        assertEquals(100, controller.state.value.progress)
        assertFalse(controller.state.value.isLoading)
    }

    @Test
    fun restoreSession_setsZoomAndLoadsUrl() {
        controller.restoreSession("https://example.com/saved", 150, UserAgentMode.DESKTOP)

        val state = controller.state.value
        assertEquals("https://example.com/saved", state.url)
        assertEquals(150, state.zoom)
        assertTrue(state.isLoading)
    }
}
