package com.sesbyte.sesnet.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [RendererCrashHandler] (HFR-03, NFR-R1, NFR-R4).
 */
class RendererCrashHandlerTest {

    private lateinit var controller: DefaultBrowserController
    private var destroyedWithDeadFlag: Boolean? = null
    private var bannerShown: Pair<Boolean, String?>? = null
    private lateinit var handler: RendererCrashHandler

    @Before
    fun setUp() {
        controller = DefaultBrowserController(
            webViewHolder = null,
            webViewProvider = { null }
        )
        destroyedWithDeadFlag = null
        bannerShown = null

        handler = RendererCrashHandler(
            webViewHolder = null,
            browserController = controller,
            onDestroyWebView = { isDead -> destroyedWithDeadFlag = isDead },
            onCrashBannerRequired = { didCrash, url -> bannerShown = Pair(didCrash, url) }
        )
    }

    @Test
    fun onRendererProcessGone_handlesCrashGracefully() {
        controller.loadUrl("https://example.com/crash-test")

        val result = handler.onRendererProcessGone(didCrash = true)

        assertTrue("Handler must return true to prevent application termination", result)
        assertEquals(true, destroyedWithDeadFlag)
        assertEquals("https://example.com/crash-test", handler.lastCrashedUrl)
        assertEquals(Pair(true, "https://example.com/crash-test"), bannerShown)
        assertTrue(controller.state.value.error?.contains("crash") == true)
    }

    @Test
    fun onRendererProcessGone_handlesSystemReclaimGracefully() {
        controller.loadUrl("https://example.com/reclaim-test")

        val result = handler.onRendererProcessGone(didCrash = false)

        assertTrue(result)
        assertEquals(true, destroyedWithDeadFlag)
        assertEquals(Pair(false, "https://example.com/reclaim-test"), bannerShown)
        assertTrue(controller.state.value.error?.contains("reclaimed") == true)
    }

    @Test
    fun retry_reloadsLastCrashedUrlAndClearsStoredState() {
        controller.loadUrl("https://example.com/page-to-recover")
        handler.onRendererProcessGone(didCrash = true)

        handler.retry()

        assertEquals("https://example.com/page-to-recover", controller.state.value.url)
        assertNull("lastCrashedUrl should be cleared after retry", handler.lastCrashedUrl)
        assertTrue(controller.state.value.isLoading)
    }

    @Test
    fun retry_noOpWhenNoCrashedUrl() {
        handler.retry()
        assertNull(controller.state.value.url)
    }
}
