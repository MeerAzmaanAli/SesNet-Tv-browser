package com.sesbyte.sesnet.browser

import android.app.Activity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient

/**
 * Manages fullscreen video display and keep-screen-on lifecycle (FR-14, HFR-07, HFR-11).
 *
 * Ensures FLAG_KEEP_SCREEN_ON is held strictly while video is actively playing or fullscreen,
 * and always cleanly released afterwards to prevent TV screen burn-in and energy waste (HFR-07).
 */
class FullscreenVideoHolder(
    private val activity: Activity,
    private val fullscreenContainer: ViewGroup,
    private val onFullscreenChanged: (Boolean) -> Unit = {}
) {
    var isFullscreen: Boolean = false
        private set

    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    /**
     * Enters fullscreen video mode.
     */
    fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
        if (customView != null) {
            callback.onCustomViewHidden()
            return
        }

        customView = view
        customViewCallback = callback
        isFullscreen = true

        fullscreenContainer.addView(view)
        fullscreenContainer.visibility = View.VISIBLE

        // Keep TV screen awake during video playback (HFR-07)
        activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Hide system UI / enter immersive mode
        @Suppress("DEPRECATION")
        activity.window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            )

        onFullscreenChanged(true)
    }

    /**
     * Exits fullscreen video mode and releases keep-screen-on flag.
     */
    fun onHideCustomView() {
        if (!isFullscreen) return

        customView?.let { fullscreenContainer.removeView(it) }
        customView = null
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
        isFullscreen = false

        fullscreenContainer.visibility = View.GONE

        // Release keep-screen-on flag (HFR-07)
        activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Restore normal UI visibility
        @Suppress("DEPRECATION")
        activity.window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_VISIBLE

        onFullscreenChanged(false)
    }

    /**
     * Handles the Back key event when fullscreen video is active (HFR-11 Back priority chain).
     *
     * @return true if fullscreen video was dismissed; false otherwise.
     */
    fun handleBack(): Boolean {
        if (isFullscreen) {
            onHideCustomView()
            return true
        }
        return false
    }

    /**
     * Cleans up fullscreen state on Activity pause, stop, or destroy to guarantee
     * that keep-screen-on is released (HFR-07).
     */
    fun cleanup() {
        if (isFullscreen) {
            onHideCustomView()
        }
    }
}
