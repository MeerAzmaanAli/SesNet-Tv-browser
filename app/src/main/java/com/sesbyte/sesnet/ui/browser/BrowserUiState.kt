package com.sesbyte.sesnet.ui.browser

import com.sesbyte.sesnet.browser.BrowserDialog
import com.sesbyte.sesnet.domain.UserAgentMode
import com.sesbyte.sesnet.input.InputMode

/**
 * UI state for the browser screen (Section 4.3, FR-08, FR-09, NFR-U1, HFR-44).
 */
data class BrowserUiState(
    val currentUrl: String = "",
    val title: String = "",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val isSecure: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val inputMode: InputMode = InputMode.POINTER,
    val isScrollLocked: Boolean = false,
    val isOverlayVisible: Boolean = false,
    val isFullscreenVideo: Boolean = false,
    val errorMessage: String? = null,
    val zoom: Int = 100,
    val userAgentMode: UserAgentMode = UserAgentMode.AUTO,
    val activeDialog: BrowserDialog? = null,
    val isVoiceInputAvailable: Boolean = false,
    val isVoiceListening: Boolean = false,
    val isCurrentPageInQuickAccess: Boolean = false,
    val overlayTimeoutSec: Int = 5,
    val reduceMotion: Boolean = false,
    val showFirstRunHint: Boolean = false,
    val isKeyLegendOpen: Boolean = false,
    val modeIndicatorMessage: String? = null
)
