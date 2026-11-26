package com.sesbyte.sesnet.browser

/**
 * Handles graceful recovery when the underlying Chromium renderer process crashes or is killed by the OS (HFR-03, NFR-R1, NFR-R4).
 */
class RendererCrashHandler(
    private val webViewHolder: WebViewHolder? = null,
    private val browserController: BrowserController? = null,
    private val onDestroyWebView: (isRendererDead: Boolean) -> Unit = { isDead -> webViewHolder?.destroyWebView(isDead) },
    private val onCrashBannerRequired: (didCrash: Boolean, lastUrl: String?) -> Unit = { _, _ -> }
) {
    var lastCrashedUrl: String? = null
        private set

    /**
     * Invoked when onRenderProcessGone is triggered.
     * Tears down the dead WebView cleanly and updates state without crashing the host app.
     *
     * @param didCrash true if renderer crashed; false if killed by system due to low memory.
     * @return true to notify system that crash was handled, preventing app termination (NFR-R1).
     */
    fun onRendererProcessGone(didCrash: Boolean): Boolean {
        val currentUrl = browserController?.state?.value?.url
        lastCrashedUrl = currentUrl

        // Destroy dead WebView instance safely
        onDestroyWebView(true)

        val message = if (didCrash) {
            "The web page encountered a crash. Tap Retry to reload."
        } else {
            "The system reclaimed the web page renderer. Tap Retry to reload."
        }

        browserController?.onReceivedError(message)
        onCrashBannerRequired(didCrash, currentUrl)
        return true
    }

    /**
     * Reloads the last crashed URL using a newly created WebView instance.
     */
    fun retry() {
        val url = lastCrashedUrl ?: return
        lastCrashedUrl = null
        browserController?.loadUrl(url)
    }
}
