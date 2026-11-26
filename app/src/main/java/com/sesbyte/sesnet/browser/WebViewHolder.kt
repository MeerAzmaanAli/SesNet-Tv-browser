package com.sesbyte.sesnet.browser

import android.app.Activity
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.MutableContextWrapper
import android.view.ViewGroup
import android.webkit.WebView

/**
 * Holder managing a single, reusable [WebView] instance across Activity lifecycles (D-002, D-011, HFR-10).
 *
 * Uses [MutableContextWrapper] so the underlying WebView can survive configuration changes
 * (orientation, display size, locale) without reloading the page or leaking the Activity.
 */
class WebViewHolder(
    appContext: Context
) {

    private val mutableContext = MutableContextWrapper(appContext)
    private var activeWebView: WebView? = null
    private var isAttachedToWindow: Boolean = false

    val webView: WebView?
        get() = activeWebView

    /**
     * Attaches the [activity] context to the WebView holder upon Activity creation or resume.
     */
    fun attachActivity(activity: Activity) {
        mutableContext.baseContext = activity
        isAttachedToWindow = true
    }

    /**
     * Detaches the Activity context on Activity destroy, falling back to Application context
     * to prevent Activity memory leaks across configuration changes (HFR-10).
     */
    fun detachActivity(appContext: Context) {
        isAttachedToWindow = false
        mutableContext.baseContext = appContext
        // Detach from parent view tree
        activeWebView?.let { webView ->
            (webView.parent as? ViewGroup)?.removeView(webView)
        }
    }

    /**
     * Lazily retrieves the current [WebView] or creates a new one via [WebViewFactory].
     */
    fun getOrCreateWebView(): WebView {
        var webView = activeWebView
        if (webView == null) {
            webView = WebViewFactory.createWebView(mutableContext)
            activeWebView = webView
        }
        return webView
    }

    /**
     * Returns true if a WebView instance currently exists in memory.
     */
    fun hasActiveWebView(): Boolean = activeWebView != null

    /**
     * Destroys and cleans up the current [WebView] instance (HFR-06, D-011, HFR-03).
     *
     * @param isRendererDead when true, skips attempting loadUrl/stopLoading on a dead renderer process.
     */
    fun destroyWebView(isRendererDead: Boolean = false) {
        val webView = activeWebView ?: return
        activeWebView = null
        isAttachedToWindow = false

        (webView.parent as? ViewGroup)?.removeView(webView)
        if (!isRendererDead) {
            try {
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.clearHistory()
                webView.removeAllViews()
            } catch (_: Exception) {
                // Ignore cleanup errors on dead webviews
            }
        }
        try {
            webView.destroy()
        } catch (_: Exception) {
            // Ignore destroy errors
        }
    }

    /**
     * Pauses WebView timers and rendering to conserve CPU and battery when stopped.
     */
    fun onPause() {
        activeWebView?.onPause()
        activeWebView?.pauseTimers()
    }

    /**
     * Resumes WebView timers and rendering when returning to foreground.
     */
    fun onResume() {
        activeWebView?.onResume()
        activeWebView?.resumeTimers()
    }

    /**
     * Responds to system memory pressure by discarding idle WebView on high pressure (HFR-06).
     */
    @Suppress("DEPRECATION")
    fun onTrimMemory(level: Int) {
        if (!isAttachedToWindow && level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE) {
            destroyWebView()
        }
    }
}
