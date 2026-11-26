package com.sesbyte.sesnet.browser

import android.view.KeyEvent
import android.webkit.WebView

/**
 * Routes remote media control keys to page media elements (FR-14, HFR-17).
 * Strictly avoids UI dependencies (Section 4.4).
 */
class MediaKeyRouter {

    /**
     * Checks if the given key event is a remote media control key.
     */
    fun isMediaKey(keyCode: Int): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_STOP,
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
            KeyEvent.KEYCODE_MEDIA_REWIND,
            KeyEvent.KEYCODE_MEDIA_NEXT,
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> true
            else -> false
        }
    }

    /**
     * Forwards the media key event into the target WebView.
     */
    fun dispatchMediaKey(webView: WebView, event: KeyEvent): Boolean {
        if (!isMediaKey(event.keyCode)) {
            return false
        }
        return webView.dispatchKeyEvent(event)
    }
}
