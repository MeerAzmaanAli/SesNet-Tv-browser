package com.sesbyte.sesnet.browser

import android.view.KeyEvent
import android.webkit.WebView

/**
 * Manages native directional focus navigation for the hosted WebView (D-016, SP-2).
 *
 * Relies exclusively on Chromium's internal spatial navigation engine.
 * Deliberately does NOT inject custom JavaScript DOM-traversal layers in v1 (D-016).
 */
class FocusModeController {

    /**
     * Forwards remote D-pad directional and activation keys directly to the WebView.
     */
    fun dispatchKeyEvent(webView: WebView, event: KeyEvent): Boolean {
        return when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER -> {
                webView.dispatchKeyEvent(event)
            }
            KeyEvent.KEYCODE_PAGE_UP -> {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    webView.pageUp(false)
                }
                true
            }
            KeyEvent.KEYCODE_PAGE_DOWN -> {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    webView.pageDown(false)
                }
                true
            }
            else -> false
        }
    }

    /**
     * Enables spatial navigation mode in WebView settings.
     */
    fun configureSpatialNavigation(webView: WebView) {
        // Chromium WebView supports directional D-pad movement natively
        webView.isFocusable = true
        webView.isFocusableInTouchMode = true
    }
}
