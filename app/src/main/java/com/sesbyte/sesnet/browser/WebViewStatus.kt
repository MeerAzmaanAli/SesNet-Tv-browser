package com.sesbyte.sesnet.browser

/**
 * Compatibility status of the device's system WebView (HFR-35, D-018).
 */
sealed interface WebViewStatus {
    /**
     * System WebView is present and meets the minimum recommended Chromium version (>= 100).
     */
    data class Compatible(
        val majorVersion: Int,
        val versionName: String,
        val packageName: String
    ) : WebViewStatus

    /**
     * System WebView is present but below the minimum recommended Chromium version (< 100).
     * Warns user with "Continue anyway", never a hard block (HFR-35).
     */
    data class Outdated(
        val majorVersion: Int,
        val versionName: String,
        val packageName: String
    ) : WebViewStatus

    /**
     * System WebView package is missing or failed to initialize.
     */
    data object Missing : WebViewStatus
}
