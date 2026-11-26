package com.sesbyte.sesnet.browser

import android.webkit.HttpAuthHandler
import android.webkit.JsPromptResult
import android.webkit.JsResult
import com.sesbyte.sesnet.domain.UserAgentMode
import kotlinx.coroutines.flow.StateFlow

/**
 * Interface controlling browser navigation and exposing observable state (FR-10, Section 4.5).
 */
interface BrowserController {

    /**
     * Observable throttled browser state flow.
     */
    val state: StateFlow<BrowserState>

    /**
     * Loads the target web page URL.
     */
    fun loadUrl(url: String)

    /**
     * Navigates back in history if possible.
     *
     * @return True if navigation occurred, false if back history was empty.
     */
    fun goBack(): Boolean

    /**
     * Navigates forward in history if possible.
     *
     * @return True if navigation occurred, false if forward history was empty.
     */
    fun goForward(): Boolean

    /**
     * Reloads the current page.
     */
    fun reload()

    /**
     * Stops loading the active page.
     */
    fun stopLoading()

    /**
     * Updates zoom level (clamped between 50% and 300%).
     */
    fun setZoom(zoomPercent: Int)

    /**
     * Configures the active User-Agent string mode.
     */
    fun setUserAgentMode(mode: UserAgentMode)

    /**
     * Clears cookies and local web storage for the specified origin.
     */
    fun clearSiteData(origin: String)

    /**
     * Clears HTTP disk cache across all sites (FR-16).
     */
    fun clearCache()

    /**
     * Clears all cookies, storage, cache, and form data across all origins (FR-16).
     */
    fun clearAllData()

    /**
     * Restores browser session state after process restoration.
     */
    fun restoreSession(url: String, zoomPercent: Int, mode: UserAgentMode)

    /**
     * Internal callback for progress updates.
     */
    fun onProgressChanged(newProgress: Int)

    /**
     * Internal callback when document title changes.
     */
    fun onReceivedTitle(title: String)

    /**
     * Internal callback when page load begins.
     */
    fun onPageStarted(url: String)

    /**
     * Internal callback when page load finishes.
     */
    fun onPageFinished(url: String)

    /**
     * Internal callback when page load error occurs.
     */
    fun onReceivedError(error: String)

    /**
     * Internal callback for fullscreen HTML5 video mode changes.
     */
    fun setFullscreen(isFullscreen: Boolean)

    /**
     * Dismisses and cancels any active browser dialog.
     */
    fun dismissActiveDialog()

    /**
     * Displays a TV-friendly JavaScript alert dialog (HFR-25).
     */
    fun onJsAlertRequested(message: String, result: JsResult)

    /**
     * Displays a TV-friendly JavaScript confirm dialog (HFR-25).
     */
    fun onJsConfirmRequested(message: String, result: JsResult)

    /**
     * Displays a TV-friendly JavaScript prompt dialog (HFR-25).
     */
    fun onJsPromptRequested(message: String, defaultValue: String, result: JsPromptResult)

    /**
     * Displays a TV-friendly HTTP authentication dialog (HFR-25).
     */
    fun onHttpAuthRequested(host: String, realm: String, handler: HttpAuthHandler)

    /**
     * Cleans up browser and resets navigation history when user returns to Home.
     */
    fun clearOnHome() {}

    /**
     * Registers callbacks for HTML5 fullscreen custom view display (FR-14, HFR-07).
     */
    fun setCustomViewCallbacks(
        onShow: ((android.view.View, android.webkit.WebChromeClient.CustomViewCallback) -> Unit)?,
        onHide: (() -> Unit)?
    ) {}
}
