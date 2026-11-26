package com.sesbyte.sesnet.ui.settings

/**
 * Event callbacks for Settings screen interactions (Section 4.5, FR-20, HFR-34, HFR-42).
 */
data class SettingsActions(
    val onSearchEngineCycle: () -> Unit,
    val onCursorSizeCycle: () -> Unit,
    val onCursorSpeedCycle: () -> Unit,
    val onCursorColorCycle: () -> Unit,
    val onAccelerationToggle: () -> Unit,
    val onOverlayTimeoutCycle: () -> Unit,
    val onDefaultZoomCycle: () -> Unit,
    val onThirdPartyCookiesToggle: () -> Unit,
    val onClearOnExitToggle: () -> Unit,
    val onReduceMotionToggle: () -> Unit,
    val onHighContrastToggle: () -> Unit,
    val onClearSiteData: () -> Unit,
    val onClearCache: () -> Unit,
    val onClearAllData: () -> Unit,
    val onDismissClearDialog: () -> Unit,
    val onConfirmClearSite: () -> Unit,
    val onConfirmClearCache: () -> Unit,
    val onConfirmClearAll: () -> Unit,
    val onOpenAbout: () -> Unit,
    val onDismissAbout: () -> Unit,
    val onOpenKnownLimits: () -> Unit,
    val onDismissKnownLimits: () -> Unit,
    val onNavigateBack: () -> Unit
)
