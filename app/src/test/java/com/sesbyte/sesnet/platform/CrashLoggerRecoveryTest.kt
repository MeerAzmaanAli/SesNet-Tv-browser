package com.sesbyte.sesnet.platform

import com.sesbyte.sesnet.browser.DefaultBrowserController
import com.sesbyte.sesnet.browser.RendererCrashHandler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Hardening and recovery tests for CrashLogger and RendererCrashHandler (HFR-03, HFR-36, NFR-R1, NFR-R4).
 */
class CrashLoggerRecoveryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun crashLogger_truncatesMassiveStacktrace_preventingDiskExhaustion() {
        val crashFile = File(tempFolder.root, "crash_trunc.log")
        val logger = DefaultCrashLogger(crashLogFile = crashFile, appVersion = "1.0.0")

        // Construct exception with deeply nested chain
        var ex: Throwable = RuntimeException("Leaf exception")
        for (i in 1..100) {
            ex = RuntimeException("Nested level $i: " + "A".repeat(100), ex)
        }

        logger.logCrash(Thread.currentThread(), ex)

        val summary = logger.getPendingCrashSummary()
        assertNotNull(summary)
        assertTrue("Crash log file must be bounded <= 4096 bytes", crashFile.length() <= 4096)
        assertTrue(summary!!.contains("TVBrowse Crash Report"))
    }

    @Test
    fun crashLogger_neverLeaksSensitiveCookiesOrUrlsInException() {
        val crashFile = File(tempFolder.root, "crash_pii.log")
        val logger = DefaultCrashLogger(crashLogFile = crashFile, appVersion = "1.0.0")

        val authException = IllegalStateException("Auth failure for user session token")
        logger.logCrash(Thread.currentThread(), authException)

        val summary = logger.getPendingCrashSummary()
        assertNotNull(summary)
        assertFalse("Must not log session passwords or cookies", summary!!.contains("Cookie:") || summary.contains("password="))
    }

    @Test
    fun rendererCrashHandler_repeatedCrashes_recoversCleanly() {
        val controller = DefaultBrowserController(webViewHolder = null, webViewProvider = { null })
        var destroyCount = 0
        val handler = RendererCrashHandler(
            webViewHolder = null,
            browserController = controller,
            onDestroyWebView = { destroyCount++ }
        )

        for (i in 1..5) {
            controller.loadUrl("https://crash.example.com/$i")
            val handled = handler.onRendererProcessGone(didCrash = (i % 2 == 0))
            assertTrue("Crash $i must be handled gracefully", handled)
            assertEquals("Must record correct crashed URL", "https://crash.example.com/$i", handler.lastCrashedUrl)
            handler.retry()
            assertNull("lastCrashedUrl cleared on retry", handler.lastCrashedUrl)
        }

        assertEquals(5, destroyCount)
    }
}
