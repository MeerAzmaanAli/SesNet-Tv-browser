package com.sesbyte.sesnet.ui.settings

import com.sesbyte.sesnet.domain.CursorColor
import com.sesbyte.sesnet.domain.CursorSize
import com.sesbyte.sesnet.domain.SearchEngine

/**
 * Types of confirmation dialogs for data clearing in Settings (FR-16).
 */
enum class ClearDialogType {
    CLEAR_SITE,
    CLEAR_CACHE,
    CLEAR_ALL
}

/**
 * UI State for the Settings screen (Section 4.3, Section 4.5, FR-20, HFR-34, HFR-42).
 */
data class SettingsUiState(
    val searchEngine: SearchEngine = SearchEngine.DUCK_DUCK_GO,
    val cursorSize: CursorSize = CursorSize.MEDIUM,
    val cursorSpeed: Int = 3,
    val cursorColor: CursorColor = CursorColor.DEFAULT,
    val accelerationOn: Boolean = true,
    val overlayTimeoutSec: Int = 10,
    val defaultZoom: Int = 100,
    val thirdPartyCookies: Boolean = true,
    val clearOnExit: Boolean = false,
    val reduceMotion: Boolean = false,
    val highContrast: Boolean = false,
    val versionName: String = "1.0.0",
    val statusMessage: String? = null,
    val currentOrigin: String? = null,
    val activeClearDialog: ClearDialogType? = null,
    val isAboutDialogOpen: Boolean = false,
    val isKnownLimitsOpen: Boolean = false
)
