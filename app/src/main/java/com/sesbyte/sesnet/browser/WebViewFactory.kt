package com.sesbyte.sesnet.browser

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebSettings
import android.webkit.WebView
import com.sesbyte.sesnet.BuildConfig

/**
 * Factory creating and configuring secure, TV-optimized [WebView] instances (Section 4.5, HFR-27).
 */
object WebViewFactory {

    /**
     * Creates a new [WebView] instance with secure default WebSettings.
     *
     * @param context [Context], preferably wrapped in a [android.content.MutableContextWrapper].
     * @param isDebuggable Whether Chrome DevTools debugging is enabled.
     */
    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    fun createWebView(
        context: Context,
        isDebuggable: Boolean = BuildConfig.DEBUG
    ): WebView {
        val webView = WebView(context)

        webView.settings.apply {
            // JavaScript & Storage (HFR-26)
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true

            // Media playback without requiring physical touch tap (HFR-17)
            mediaPlaybackRequiresUserGesture = false

            // Strict security: disable local filesystem and content scheme access
            allowFileAccess = false
            allowContentAccess = false
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }

            // Single-window model: links and target=_blank navigate directly without popup crash (HFR-22)
            setSupportMultipleWindows(false)

            // Viewport and overview mode
            useWideViewPort = true
            loadWithOverviewMode = true

            // Built-in zoom controls off; handled by browser zoom engine (HFR-28)
            setSupportZoom(true)
            builtInZoomControls = false
            displayZoomControls = false

            // Mixed content in compatibility mode
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE

            // Remove WebView 'wv' token from default User-Agent (HFR-27)
            userAgentString = UserAgents.cleanChromeUserAgent(userAgentString)
        }

        // Web content debugging in debug builds only
        WebView.setWebContentsDebuggingEnabled(isDebuggable)

        return webView
    }
}
