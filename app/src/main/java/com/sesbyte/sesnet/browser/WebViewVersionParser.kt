package com.sesbyte.sesnet.browser

/**
 * Pure parser and evaluator for Chromium WebView versions (HFR-35, D-018).
 *
 * Rules:
 * - 110 or higher: Recommended baseline.
 * - 100 to 109: Compatible.
 * - Below 100: Outdated (warns without hard-blocking).
 * - Missing / null: Missing (blocking).
 */
object WebViewVersionParser {

    const val MINIMUM_RECOMMENDED_VERSION = 100
    const val RECOMMENDED_BASELINE_VERSION = 110

    /**
     * Extracts the numeric major version from a version string (e.g. "120.0.6099.144" -> 120).
     */
    fun parseMajorVersion(versionName: String?): Int {
        if (versionName.isNullOrBlank()) return 0
        val majorStr = versionName.trim().substringBefore(".")
        return majorStr.toIntOrNull() ?: 0
    }

    /**
     * Evaluates a version string against Chromium compatibility thresholds.
     */
    fun evaluate(versionName: String?, packageName: String? = null): WebViewStatus {
        if (versionName.isNullOrBlank()) {
            return WebViewStatus.Missing
        }
        val major = parseMajorVersion(versionName)
        val safePkg = packageName ?: "unknown"
        return when {
            major <= 0 -> WebViewStatus.Missing
            major < MINIMUM_RECOMMENDED_VERSION -> WebViewStatus.Outdated(major, versionName, safePkg)
            else -> WebViewStatus.Compatible(major, versionName, safePkg)
        }
    }
}
