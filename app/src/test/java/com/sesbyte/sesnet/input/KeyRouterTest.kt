package com.sesbyte.sesnet.input

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [KeyRouter] pure route function and Back priority chain (HFR-11, HFR-16, Section 4.10).
 */
class KeyRouterTest {

    // --- Back Priority Chain Tests (HFR-11) ---

    @Test
    fun backChain_priority1_closesKeyboardWhenOpen() {
        val state = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            isKeyboardVisible = true,
            isDialogOpen = true,
            isOverlayVisible = true,
            isFullscreenVideo = true,
            canWebViewGoBack = true
        )
        val action = KeyRouter.route(KeyEvent.KEYCODE_BACK, isDown = true, state)
        assertEquals(KeyRouterAction.HandleBack(BackTarget.DISMISS_KEYBOARD), action)
    }

    @Test
    fun backChain_priority2_closesDialogWhenKeyboardClosed() {
        val state = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            isKeyboardVisible = false,
            isDialogOpen = true,
            isOverlayVisible = true,
            isFullscreenVideo = true,
            canWebViewGoBack = true
        )
        val action = KeyRouter.route(KeyEvent.KEYCODE_BACK, isDown = true, state)
        assertEquals(KeyRouterAction.HandleBack(BackTarget.DISMISS_DIALOG), action)
    }

    @Test
    fun backChain_priority3_closesOverlayWhenDialogClosed() {
        val state = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            isOverlayVisible = true,
            isFullscreenVideo = true,
            canWebViewGoBack = true
        )
        val action = KeyRouter.route(KeyEvent.KEYCODE_BACK, isDown = true, state)
        assertEquals(KeyRouterAction.HandleBack(BackTarget.DISMISS_OVERLAY), action)
    }

    @Test
    fun backChain_priority4_exitsFullscreenVideoWhenOverlayClosed() {
        val state = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            isFullscreenVideo = true,
            canWebViewGoBack = true
        )
        val action = KeyRouter.route(KeyEvent.KEYCODE_BACK, isDown = true, state)
        assertEquals(KeyRouterAction.HandleBack(BackTarget.EXIT_FULLSCREEN_VIDEO), action)
    }

    @Test
    fun backChain_priority5_navigatesWebViewHistoryWhenCanGoBack() {
        val state = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            canWebViewGoBack = true
        )
        val action = KeyRouter.route(KeyEvent.KEYCODE_BACK, isDown = true, state)
        assertEquals(KeyRouterAction.HandleBack(BackTarget.WEBVIEW_GO_BACK), action)
    }

    @Test
    fun backChain_priority6_navigatesHomeFromBrowserWhenHistoryEmpty() {
        val state = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            canWebViewGoBack = false
        )
        val action = KeyRouter.route(KeyEvent.KEYCODE_BACK, isDown = true, state)
        assertEquals(KeyRouterAction.HandleBack(BackTarget.NAVIGATE_HOME), action)
    }

    @Test
    fun backChain_priority6_navigatesHomeFromSettings() {
        val state = KeyRouterUiState(
            screen = ScreenState.SETTINGS
        )
        val action = KeyRouter.route(KeyEvent.KEYCODE_BACK, isDown = true, state)
        assertEquals(KeyRouterAction.HandleBack(BackTarget.NAVIGATE_HOME), action)
    }

    @Test
    fun backChain_priority7_triggersExitGuardOnHomeScreen() {
        val state = KeyRouterUiState(
            screen = ScreenState.HOME
        )
        val action = KeyRouter.route(KeyEvent.KEYCODE_BACK, isDown = true, state)
        assertEquals(KeyRouterAction.HandleBack(BackTarget.EXIT_APP_GUARD), action)
    }

    // --- Keyboard Passthrough (HFR-16) ---

    @Test
    fun keyboardVisible_passesThroughAllKeysToSystem() {
        val state = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            isKeyboardVisible = true
        )

        assertEquals(KeyRouterAction.PassThrough, KeyRouter.route(KeyEvent.KEYCODE_DPAD_UP, true, state))
        assertEquals(KeyRouterAction.PassThrough, KeyRouter.route(KeyEvent.KEYCODE_DPAD_CENTER, true, state))
        assertEquals(KeyRouterAction.PassThrough, KeyRouter.route(KeyEvent.KEYCODE_A, true, state))
    }

    // --- Compose Focus Screens (Home, Settings, Dialogs, Overlay) ---

    @Test
    fun homeScreen_routesDpadAndConfirmToComposeFocus() {
        val state = KeyRouterUiState(screen = ScreenState.HOME)

        assertEquals(KeyRouterAction.FocusCompose, KeyRouter.route(KeyEvent.KEYCODE_DPAD_UP, true, state))
        assertEquals(KeyRouterAction.FocusCompose, KeyRouter.route(KeyEvent.KEYCODE_DPAD_CENTER, true, state))
        assertEquals(KeyRouterAction.Consume, KeyRouter.route(KeyEvent.KEYCODE_MENU, true, state))
    }

    @Test
    fun overlayVisible_routesToComposeFocusExceptMenuToggle() {
        val state = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            isOverlayVisible = true
        )

        assertEquals(KeyRouterAction.FocusCompose, KeyRouter.route(KeyEvent.KEYCODE_DPAD_DOWN, true, state))
        assertEquals(KeyRouterAction.ToggleOverlay, KeyRouter.route(KeyEvent.KEYCODE_MENU, true, state))
    }

    // --- Pointer Mode Navigation ---

    @Test
    fun browserPointerMode_routesDpadToMoveCursor() {
        val state = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            inputMode = InputMode.POINTER
        )

        val upAction = KeyRouter.route(KeyEvent.KEYCODE_DPAD_UP, isDown = true, state)
        assertEquals(KeyRouterAction.MoveCursor(CursorMath.DIR_UP, isDown = true), upAction)

        val rightAction = KeyRouter.route(KeyEvent.KEYCODE_DPAD_RIGHT, isDown = false, state)
        assertEquals(KeyRouterAction.MoveCursor(CursorMath.DIR_RIGHT, isDown = false), rightAction)
    }

    @Test
    fun browserPointerMode_routesConfirmToCursorClick() {
        val state = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            inputMode = InputMode.POINTER
        )

        val downAction = KeyRouter.route(KeyEvent.KEYCODE_DPAD_CENTER, isDown = true, state)
        assertEquals(KeyRouterAction.CursorClick(isDown = true), downAction)

        val upAction = KeyRouter.route(KeyEvent.KEYCODE_ENTER, isDown = false, state)
        assertEquals(KeyRouterAction.CursorClick(isDown = false), upAction)
    }

    // --- Focus Mode Navigation ---

    @Test
    fun browserFocusMode_forwardsDpadAndConfirmToWebView() {
        val state = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            inputMode = InputMode.FOCUS
        )

        assertEquals(KeyRouterAction.ForwardToWebView, KeyRouter.route(KeyEvent.KEYCODE_DPAD_UP, true, state))
        assertEquals(KeyRouterAction.ForwardToWebView, KeyRouter.route(KeyEvent.KEYCODE_DPAD_CENTER, true, state))
    }

    // --- Shortcuts & Media Across Browser Modes ---

    @Test
    fun browser_menuTogglesOverlay() {
        val state = KeyRouterUiState(screen = ScreenState.BROWSER)
        assertEquals(KeyRouterAction.ToggleOverlay, KeyRouter.route(KeyEvent.KEYCODE_MENU, true, state))
    }

    @Test
    fun browser_mediaKeysForwardToMedia() {
        val state = KeyRouterUiState(screen = ScreenState.BROWSER)
        assertEquals(KeyRouterAction.ForwardToMedia, KeyRouter.route(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, true, state))
    }

    @Test
    fun browser_channelKeysScrollPage() {
        val state = KeyRouterUiState(screen = ScreenState.BROWSER)
        assertEquals(KeyRouterAction.PageScroll(isUp = true), KeyRouter.route(KeyEvent.KEYCODE_CHANNEL_UP, true, state))
        assertEquals(KeyRouterAction.PageScroll(isUp = false), KeyRouter.route(KeyEvent.KEYCODE_CHANNEL_DOWN, true, state))
    }

    // --- Scroll Lock Sub-Mode ---

    @Test
    fun browserPointerMode_assistKeyTogglesScrollLock() {
        val state = KeyRouterUiState(screen = ScreenState.BROWSER, inputMode = InputMode.POINTER)
        assertEquals(KeyRouterAction.ToggleScrollLock, KeyRouter.route(KeyEvent.KEYCODE_ASSIST, true, state))
        assertEquals(KeyRouterAction.Consume, KeyRouter.route(KeyEvent.KEYCODE_ASSIST, false, state))
        assertEquals(KeyRouterAction.ToggleScrollLock, KeyRouter.route(KeyEvent.KEYCODE_VOICE_ASSIST, true, state))
        assertEquals(KeyRouterAction.ToggleScrollLock, KeyRouter.route(KeyEvent.KEYCODE_SEARCH, true, state))
    }

    @Test
    fun browserScrollLocked_routesDpadToScrollAtCursor_andConfirmOrBackExits() {
        val state = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            inputMode = InputMode.POINTER,
            isScrollLocked = true,
            canWebViewGoBack = true
        )
        assertEquals(KeyRouterAction.ScrollAtCursor(CursorMath.DIR_DOWN, true), KeyRouter.route(KeyEvent.KEYCODE_DPAD_DOWN, true, state))
        assertEquals(KeyRouterAction.ScrollAtCursor(CursorMath.DIR_LEFT, false), KeyRouter.route(KeyEvent.KEYCODE_DPAD_LEFT, false, state))
        assertEquals(KeyRouterAction.Consume, KeyRouter.route(KeyEvent.KEYCODE_DPAD_CENTER, true, state))
        assertEquals(KeyRouterAction.Consume, KeyRouter.route(KeyEvent.KEYCODE_DPAD_CENTER, false, state))
        assertEquals(KeyRouterAction.HandleBack(BackTarget.EXIT_SCROLL_LOCK), KeyRouter.route(KeyEvent.KEYCODE_BACK, true, state))
    }
}
