package com.sesbyte.sesnet.input

/**
 * Snapshot of UI state required by [KeyRouter] to determine routing (Section 4.5).
 */
data class KeyRouterUiState(
    val screen: ScreenState = ScreenState.HOME,
    val isKeyboardVisible: Boolean = false,
    val isDialogOpen: Boolean = false,
    val isOverlayVisible: Boolean = false,
    val isFullscreenVideo: Boolean = false,
    val canWebViewGoBack: Boolean = false,
    val inputMode: InputMode = InputMode.POINTER,
    val isScrollLocked: Boolean = false
)
