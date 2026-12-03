package com.sesbyte.sesnet.input

/**
 * Destinations for the Back key priority chain (HFR-11).
 *
 * Ordered strictly by evaluation precedence:
 * 1. Close system keyboard
 * 2. Dismiss active dialog
 * 3. Dismiss overlay toolbar
 * 4. Exit fullscreen video
 * 5. Navigate WebView back history
 * 6. Return to Home screen
 * 7. Exit app double-press guard
 */
enum class BackTarget {
    DISMISS_KEYBOARD,
    DISMISS_DIALOG,
    DISMISS_OVERLAY,
    EXIT_FULLSCREEN_VIDEO,
    EXIT_SCROLL_LOCK,
    WEBVIEW_GO_BACK,
    NAVIGATE_HOME,
    EXIT_APP_GUARD
}
