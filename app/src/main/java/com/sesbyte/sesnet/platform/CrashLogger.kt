package com.sesbyte.sesnet.platform

/**
 * Uncaught exception logger and startup crash inspector (HFR-36, Section 4.5).
 *
 * Writes small crash summaries to local storage because sideloaded TV devices lack Play Console telemetry.
 */
interface CrashLogger {

    /**
     * Installs global uncaught exception handler hook.
     */
    fun init()

    /**
     * Checks if a previous crash occurred and returns a short summary, or null if clean.
     */
    fun getPendingCrashSummary(): String?

    /**
     * Dismisses and removes the pending crash log.
     */
    fun clearPendingCrash()
}
