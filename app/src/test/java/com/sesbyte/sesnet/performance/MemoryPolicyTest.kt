package com.sesbyte.sesnet.performance

import android.content.ComponentCallbacks2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying memory policy thresholds, idle timers, and trim responses (NFR-P6, HFR-06).
 */
@Suppress("DEPRECATION")
class MemoryPolicyTest {

    @Test
    fun idleCleanup_triggersAtNinetySecondsOnHome() {
        assertFalse(MemoryPolicy.isIdleCleanupDue(89_000L, isAttachedToWindow = false))
        assertTrue(MemoryPolicy.isIdleCleanupDue(90_000L, isAttachedToWindow = false))
        assertTrue(MemoryPolicy.isIdleCleanupDue(120_000L, isAttachedToWindow = false))
    }

    @Test
    fun idleCleanup_neverDestroysAttachedWebView() {
        // When attached (user is browsing), never destroy
        assertFalse(MemoryPolicy.isIdleCleanupDue(120_000L, isAttachedToWindow = true))
    }

    @Test
    fun trimMemory_destroysIdleWebViewOnModerateOrRunningLow() {
        assertTrue(
            "TRIM_MEMORY_MODERATE on unattached WebView must destroy",
            MemoryPolicy.shouldDestroyIdleWebView(ComponentCallbacks2.TRIM_MEMORY_MODERATE, isAttachedToWindow = false)
        )
        assertTrue(
            "TRIM_MEMORY_RUNNING_LOW on unattached WebView must destroy",
            MemoryPolicy.shouldDestroyIdleWebView(ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW, isAttachedToWindow = false)
        )
        assertTrue(
            "TRIM_MEMORY_COMPLETE on unattached WebView must destroy",
            MemoryPolicy.shouldDestroyIdleWebView(ComponentCallbacks2.TRIM_MEMORY_COMPLETE, isAttachedToWindow = false)
        )
    }

    @Test
    fun trimMemory_doesNotDestroyAttachedWebView() {
        assertFalse(
            MemoryPolicy.shouldDestroyIdleWebView(ComponentCallbacks2.TRIM_MEMORY_COMPLETE, isAttachedToWindow = true)
        )
    }

    @Test
    fun budgets_matchArchitectureSpecifications() {
        assertEquals(70, MemoryPolicy.APP_PSS_BUDGET_HOME_MB)
        assertEquals(90, MemoryPolicy.APP_PSS_BUDGET_BROWSER_MB)
        assertEquals(2 * 1024 * 1024L, MemoryPolicy.MAX_FAVICON_CACHE_BYTES)
    }
}
