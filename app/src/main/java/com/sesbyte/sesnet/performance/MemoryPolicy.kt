package com.sesbyte.sesnet.performance

import android.content.ComponentCallbacks2

/**
 * Manages memory policy, idle cleanup thresholds, and system trim responses (NFR-P6, HFR-06, Section 4.9).
 */
object MemoryPolicy {

    /**
     * Idle duration on Home screen before reclaiming unused WebView instance.
     */
    const val IDLE_HOME_CLEANUP_TIMEOUT_MS: Long = 90_000L // 90 seconds (HFR-06)

    /**
     * Maximum in-memory LRU cache size for Favicons (Section 4.9).
     */
    const val MAX_FAVICON_CACHE_BYTES: Long = 2 * 1024 * 1024L // 2 MB

    /**
     * App-owned PSS budget on Home screen (NFR-P6).
     */
    const val APP_PSS_BUDGET_HOME_MB: Int = 70

    /**
     * App-owned PSS budget in browser (NFR-P6).
     */
    const val APP_PSS_BUDGET_BROWSER_MB: Int = 90

    /**
     * Evaluates whether a trim memory level requires discarding the idle WebView instance (HFR-06).
     */
    @Suppress("DEPRECATION")
    fun shouldDestroyIdleWebView(trimLevel: Int, isAttachedToWindow: Boolean): Boolean {
        if (isAttachedToWindow) return false
        return trimLevel >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
            trimLevel >= ComponentCallbacks2.TRIM_MEMORY_MODERATE
    }

    /**
     * Evaluates whether idle duration on Home warrants destroying the inactive WebView (HFR-06).
     */
    fun isIdleCleanupDue(idleDurationMs: Long, isAttachedToWindow: Boolean): Boolean {
        if (isAttachedToWindow) return false
        return idleDurationMs >= IDLE_HOME_CLEANUP_TIMEOUT_MS
    }
}
