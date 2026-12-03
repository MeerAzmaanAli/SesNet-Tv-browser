package com.sesbyte.sesnet.input

import android.view.KeyEvent

/**
 * Pure route function receiving remote key events and determining actions (Section 4.5, Section 4.10).
 *
 * Implements:
 * - HFR-11: Back key priority chain (Keyboard -> Dialog -> Overlay -> Fullscreen Video -> WebView history -> Home -> Exit Guard)
 * - HFR-16: System keyboard input isolation
 * - Section 4.10: Full remote key mapping across Home, Browser (Pointer/Focus), and Fullscreen Video
 */
object KeyRouter {

    /**
     * Determines the [KeyRouterAction] for an incoming key event.
     */
    fun route(
        keyCode: Int,
        isDown: Boolean,
        uiState: KeyRouterUiState
    ): KeyRouterAction {
        // 1. Back key priority chain (HFR-11)
        if (KeyMap.isBack(keyCode)) {
            return if (!isDown) {
                KeyRouterAction.Consume
            } else {
                resolveBackAction(uiState)
            }
        }

        // 2. Keyboard visible: D-pad and typing belong to system IME (HFR-16)
        if (uiState.isKeyboardVisible) {
            return KeyRouterAction.PassThrough
        }

        // 3. Active modal dialog: handled by Compose focus
        if (uiState.isDialogOpen) {
            return KeyRouterAction.FocusCompose
        }

        // 4. Top-level Compose screens: Home & Settings
        if (uiState.screen == ScreenState.HOME || uiState.screen == ScreenState.SETTINGS) {
            return routeHomeScreen(keyCode)
        }

        // 5. Browser Screen routing
        return routeBrowserScreen(keyCode, isDown, uiState)
    }

    private fun resolveBackAction(uiState: KeyRouterUiState): KeyRouterAction {
        return when {
            uiState.isKeyboardVisible -> KeyRouterAction.HandleBack(BackTarget.DISMISS_KEYBOARD)
            uiState.isDialogOpen -> KeyRouterAction.HandleBack(BackTarget.DISMISS_DIALOG)
            uiState.isOverlayVisible -> KeyRouterAction.HandleBack(BackTarget.DISMISS_OVERLAY)
            uiState.isFullscreenVideo -> KeyRouterAction.HandleBack(BackTarget.EXIT_FULLSCREEN_VIDEO)
            uiState.screen == ScreenState.BROWSER && uiState.inputMode == InputMode.POINTER && uiState.isScrollLocked ->
                KeyRouterAction.HandleBack(BackTarget.EXIT_SCROLL_LOCK)
            uiState.screen == ScreenState.BROWSER && uiState.canWebViewGoBack -> KeyRouterAction.HandleBack(BackTarget.WEBVIEW_GO_BACK)
            uiState.screen == ScreenState.BROWSER || uiState.screen == ScreenState.SETTINGS -> KeyRouterAction.HandleBack(BackTarget.NAVIGATE_HOME)
            else -> KeyRouterAction.HandleBack(BackTarget.EXIT_APP_GUARD)
        }
    }

    private fun routeHomeScreen(keyCode: Int): KeyRouterAction {
        return when {
            KeyMap.isMenu(keyCode) -> KeyRouterAction.Consume
            KeyMap.isPageScroll(keyCode) -> {
                val isUp = keyCode == KeyEvent.KEYCODE_CHANNEL_UP || keyCode == KeyEvent.KEYCODE_PAGE_UP
                KeyRouterAction.PageScroll(isUp)
            }
            else -> KeyRouterAction.FocusCompose
        }
    }

    private fun routeBrowserScreen(
        keyCode: Int,
        isDown: Boolean,
        uiState: KeyRouterUiState
    ): KeyRouterAction {
        // 5a. Fullscreen Video mode
        if (uiState.isFullscreenVideo) {
            return when {
                KeyMap.isMedia(keyCode) -> KeyRouterAction.ForwardToMedia
                KeyMap.isDirectional(keyCode) || KeyMap.isConfirm(keyCode) -> KeyRouterAction.ForwardToWebView
                else -> KeyRouterAction.Consume
            }
        }

        // 5b. Overlay Toolbar active: Compose handles focus, Menu toggles dismissal
        if (uiState.isOverlayVisible) {
            return when {
                KeyMap.isMenu(keyCode) -> if (isDown) KeyRouterAction.ToggleOverlay else KeyRouterAction.Consume
                else -> KeyRouterAction.FocusCompose
            }
        }

        // 5c. Standard Browser: Menu toggles overlay, media keys forward, channel keys scroll
        if (KeyMap.isMenu(keyCode)) {
            return if (isDown) KeyRouterAction.ToggleOverlay else KeyRouterAction.Consume
        }

        if (KeyMap.isMedia(keyCode)) {
            return KeyRouterAction.ForwardToMedia
        }

        if (KeyMap.isPageScroll(keyCode)) {
            val isUp = keyCode == KeyEvent.KEYCODE_CHANNEL_UP || keyCode == KeyEvent.KEYCODE_PAGE_UP
            return KeyRouterAction.PageScroll(isUp)
        }

        // 5d. Operating mode routing (Pointer / Scroll Lock vs Focus)
        return if (uiState.inputMode == InputMode.POINTER) {
            when {
                KeyMap.isScrollToggle(keyCode) -> if (isDown) KeyRouterAction.ToggleScrollLock else KeyRouterAction.Consume
                uiState.isScrollLocked && KeyMap.isDirectional(keyCode) ->
                    KeyRouterAction.ScrollAtCursor(KeyMap.toDirectionMask(keyCode), isDown)
                uiState.isScrollLocked && KeyMap.isConfirm(keyCode) ->
                    KeyRouterAction.Consume
                KeyMap.isDirectional(keyCode) -> KeyRouterAction.MoveCursor(KeyMap.toDirectionMask(keyCode), isDown)
                KeyMap.isConfirm(keyCode) -> KeyRouterAction.CursorClick(isDown)
                else -> KeyRouterAction.PassThrough
            }
        } else {
            when {
                KeyMap.isDirectional(keyCode) || KeyMap.isConfirm(keyCode) -> KeyRouterAction.ForwardToWebView
                else -> KeyRouterAction.PassThrough
            }
        }
    }
}
