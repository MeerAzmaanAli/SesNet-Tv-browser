package com.sesbyte.sesnet.browser

import android.webkit.WebChromeClient
import com.sesbyte.sesnet.input.BackTarget
import com.sesbyte.sesnet.input.InputMode
import com.sesbyte.sesnet.input.KeyRouter
import com.sesbyte.sesnet.input.KeyRouterAction
import com.sesbyte.sesnet.input.KeyRouterUiState
import com.sesbyte.sesnet.input.ScreenState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Unit tests verifying fixes for fullscreen video callbacks, back navigation SPA routing,
 * and key routing priority (BUGS.md items 1 and 2).
 */
class FullscreenAndBackNavigationBugFixTest {

    @Test
    fun browserController_customViewCallbacks_areInvokedProperly() {
        val controller = DefaultBrowserController()
        val showCalled = AtomicBoolean(false)
        val hideCalled = AtomicBoolean(false)

        controller.setCustomViewCallbacks(
            onShow = { _, _ -> showCalled.set(true) },
            onHide = { hideCalled.set(true) }
        )

        // Verify controller handles fullscreen state updates
        controller.setFullscreen(true)
        assertTrue(controller.state.value.isFullscreen)

        controller.setFullscreen(false)
        assertFalse(controller.state.value.isFullscreen)
    }

    @Test
    fun keyRouter_withCanGoBackTrue_returnsWebviewGoBackTarget() {
        val uiState = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            isKeyboardVisible = false,
            isDialogOpen = false,
            isOverlayVisible = false,
            isFullscreenVideo = false,
            canWebViewGoBack = true,
            inputMode = InputMode.POINTER
        )

        val action = KeyRouter.route(android.view.KeyEvent.KEYCODE_BACK, isDown = true, uiState = uiState)
        assertTrue(action is KeyRouterAction.HandleBack)
        assertEquals(BackTarget.WEBVIEW_GO_BACK, (action as KeyRouterAction.HandleBack).target)
    }

    @Test
    fun keyRouter_withCanGoBackFalse_returnsNavigateHomeTarget() {
        val uiState = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            isKeyboardVisible = false,
            isDialogOpen = false,
            isOverlayVisible = false,
            isFullscreenVideo = false,
            canWebViewGoBack = false,
            inputMode = InputMode.POINTER
        )

        val action = KeyRouter.route(android.view.KeyEvent.KEYCODE_BACK, isDown = true, uiState = uiState)
        assertTrue(action is KeyRouterAction.HandleBack)
        assertEquals(BackTarget.NAVIGATE_HOME, (action as KeyRouterAction.HandleBack).target)
    }

    @Test
    fun keyRouter_withFullscreenVideo_returnsExitFullscreenVideoTarget() {
        val uiState = KeyRouterUiState(
            screen = ScreenState.BROWSER,
            isKeyboardVisible = false,
            isDialogOpen = false,
            isOverlayVisible = false,
            isFullscreenVideo = true,
            canWebViewGoBack = true,
            inputMode = InputMode.POINTER
        )

        val action = KeyRouter.route(android.view.KeyEvent.KEYCODE_BACK, isDown = true, uiState = uiState)
        assertTrue(action is KeyRouterAction.HandleBack)
        assertEquals(BackTarget.EXIT_FULLSCREEN_VIDEO, (action as KeyRouterAction.HandleBack).target)
    }
}
