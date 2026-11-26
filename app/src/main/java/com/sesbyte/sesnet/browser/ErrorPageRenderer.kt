package com.sesbyte.sesnet.browser

import android.webkit.WebView

/**
 * Pure template renderer for local error and SSL warning pages (HFR-04, HFR-05, HFR-46, Section 4.7).
 *
 * Sanitizes all interpolated strings and loads HTML with [WebView.loadDataWithBaseURL]
 * using a null base URL to isolate the error page from local origin web storage (NFR-S3).
 */
object ErrorPageRenderer {

    const val DEFAULT_ERROR_TITLE = "Unable to load page"
    const val DEFAULT_ERROR_MESSAGE = "Please check your network connection or try again."
    const val DEFAULT_SSL_TITLE = "Security Warning"
    const val DEFAULT_SSL_MESSAGE = "This website's security certificate is invalid or cannot be verified."
    const val DEFAULT_CLOCK_HINT = "Tip: If this device's date or time is set incorrectly, valid security certificates may appear expired."

    /**
     * Renders a generic error page (offline, DNS, timeout).
     */
    fun renderErrorPage(
        template: String,
        title: String = "",
        message: String = "",
        failingUrl: String = ""
    ): String {
        val safeTitle = escapeHtml(if (title.isBlank()) DEFAULT_ERROR_TITLE else title)
        val safeMessage = escapeHtml(if (message.isBlank()) DEFAULT_ERROR_MESSAGE else message)
        val safeUrl = escapeHtml(failingUrl)

        return template
            .replace("{{TITLE}}", safeTitle)
            .replace("{{MESSAGE}}", safeMessage)
            .replace("{{URL}}", safeUrl)
    }

    /**
     * Renders an SSL certificate warning page with clock hint (HFR-46).
     */
    fun renderSslErrorPage(
        template: String,
        title: String = "",
        message: String = "",
        failingUrl: String = "",
        clockHint: String = ""
    ): String {
        val safeTitle = escapeHtml(if (title.isBlank()) DEFAULT_SSL_TITLE else title)
        val safeMessage = escapeHtml(if (message.isBlank()) DEFAULT_SSL_MESSAGE else message)
        val safeUrl = escapeHtml(failingUrl)
        val safeClockHint = escapeHtml(if (clockHint.isBlank()) DEFAULT_CLOCK_HINT else clockHint)

        return template
            .replace("{{TITLE}}", safeTitle)
            .replace("{{MESSAGE}}", safeMessage)
            .replace("{{URL}}", safeUrl)
            .replace("{{CLOCK_HINT}}", safeClockHint)
    }

    /**
     * Loads the rendered error HTML into the [WebView] with a null base URL (Section 4.7).
     */
    fun loadHtml(webView: WebView, html: String) {
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    /**
     * Sanitizes user or network-supplied strings for safe HTML body interpolation.
     */
    fun escapeHtml(input: String): String {
        if (input.isEmpty()) return ""
        val sb = StringBuilder(input.length)
        for (c in input) {
            when (c) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&#x27;")
                else -> sb.append(c)
            }
        }
        return sb.toString()
    }
}
