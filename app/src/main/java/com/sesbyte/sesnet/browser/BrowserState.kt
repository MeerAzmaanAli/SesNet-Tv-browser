package com.sesbyte.sesnet.browser

/**
 * Immutable snapshot of the browser UI and page loading state (FR-10, Section 4.5).
 *
 * @property url Currently loaded or active page URL.
 * @property title Page title received from WebChromeClient.
 * @property progress Throttled page loading progress (0 to 100).
 * @property canGoBack True if back history stack has entries.
 * @property canGoForward True if forward history stack has entries.
 * @property isLoading True when page is actively loading.
 * @property isSecure True if the current connection uses https scheme.
 * @property error Active error message or code, if any.
 * @property isFullscreen True when HTML5 video is displayed in fullscreen.
 * @property zoom Current text zoom percentage (clamped between 50 and 300, default 100).
 */
data class BrowserState(
    val url: String? = null,
    val title: String? = null,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isLoading: Boolean = false,
    val isSecure: Boolean = false,
    val error: String? = null,
    val isFullscreen: Boolean = false,
    val zoom: Int = 100,
    val activeDialog: BrowserDialog? = null
)
