package com.sesbyte.sesnet.browser

import android.content.Context
import android.content.pm.PackageInfo
import androidx.webkit.WebViewCompat

/**
 * Checks system WebView availability and Chromium version on startup (HFR-35, D-018).
 */
class WebViewCompatibilityChecker(
    private val packageProvider: () -> PackageInfo?
) {
    constructor(context: Context) : this({
        try {
            WebViewCompat.getCurrentWebViewPackage(context)
        } catch (_: Exception) {
            null
        }
    })

    /**
     * Inspects the current system WebView package and evaluates its compatibility status.
     */
    fun check(): WebViewStatus {
        val packageInfo = try {
            packageProvider()
        } catch (_: Exception) {
            null
        }

        if (packageInfo == null) {
            return WebViewStatus.Missing
        }

        return WebViewVersionParser.evaluate(
            versionName = packageInfo.versionName,
            packageName = packageInfo.packageName
        )
    }
}
