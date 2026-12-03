package com.sesbyte.sesnet.app

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.widget.Toast
import com.sesbyte.sesnet.browser.FullscreenVideoHolder
import com.sesbyte.sesnet.input.BackExitGuard
import com.sesbyte.sesnet.input.BackTarget
import com.sesbyte.sesnet.input.CursorEngine
import com.sesbyte.sesnet.input.CursorView
import com.sesbyte.sesnet.input.KeyMap
import com.sesbyte.sesnet.input.KeyRouter
import com.sesbyte.sesnet.input.KeyRouterAction
import com.sesbyte.sesnet.input.KeyRouterUiState
import com.sesbyte.sesnet.input.ScreenState
import com.sesbyte.sesnet.ui.browser.BrowserViewModel

/**
 * Executes [KeyRouter] decisions for [MainActivity] (Section 4.5, Section 4.10).
 */
class BrowserKeyDispatcher(
    private val cursorEngine: CursorEngine,
    private val browserViewModel: BrowserViewModel,
    private val backExitGuard: BackExitGuard
) {
    private var lastTouchDownTime: Long = 0L
    private var okHoldTriggered: Boolean = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private val okHoldRunnable = Runnable {
        okHoldTriggered = true
        (cursorEngine.cursorView as? CursorView)?.setPressedState(false)
        cursorEngine.reset()
        browserViewModel.setScrollLock(true)
    }

    fun dispatch(
        event: KeyEvent,
        currentScreen: ScreenState,
        liveCanGoBack: Boolean,
        fullscreenVideoHolder: FullscreenVideoHolder?,
        onNavigateHome: () -> Unit,
        onNavigateSettingsBack: () -> Unit,
        onExitApp: () -> Unit,
        onShowExitToast: () -> Unit,
        onSuperDispatch: (KeyEvent) -> Boolean
    ): Boolean {
        browserViewModel.userInteracted()
        val isDown = event.action == KeyEvent.ACTION_DOWN
        if (!isDown && KeyMap.isDirectional(event.keyCode)) {
            cursorEngine.onDirectionKeyUp(KeyMap.toDirectionMask(event.keyCode))
        }
        val browserState = browserViewModel.uiState.value
        val uiState = KeyRouterUiState(
            screen = currentScreen,
            isKeyboardVisible = false,
            isDialogOpen = browserState.activeDialog != null,
            isOverlayVisible = browserState.isOverlayVisible,
            isFullscreenVideo = browserState.isFullscreenVideo,
            canWebViewGoBack = liveCanGoBack || browserState.canGoBack,
            inputMode = browserState.inputMode,
            isScrollLocked = browserState.isScrollLocked
        )

        return when (val action = KeyRouter.route(event.keyCode, isDown = isDown, uiState = uiState)) {
            is KeyRouterAction.MoveCursor,
            is KeyRouterAction.ScrollAtCursor -> {
                val mask = if (action is KeyRouterAction.MoveCursor) action.directionMask else (action as KeyRouterAction.ScrollAtCursor).directionMask
                if (isDown) cursorEngine.onDirectionKeyDown(mask) else cursorEngine.onDirectionKeyUp(mask)
                true
            }
            is KeyRouterAction.ToggleScrollLock -> {
                if (isDown) {
                    cursorEngine.reset()
                    browserViewModel.toggleScrollLock()
                }
                true
            }
            is KeyRouterAction.ExitScrollLock -> {
                if (isDown) {
                    cursorEngine.reset()
                    browserViewModel.setScrollLock(false)
                }
                true
            }
            is KeyRouterAction.CursorClick -> handleCursorClick(event, isDown)
            is KeyRouterAction.HandleBack -> {
                if (isDown) {
                    mainHandler.removeCallbacks(okHoldRunnable)
                    handleBackTarget(action.target, currentScreen, fullscreenVideoHolder, onNavigateHome, onNavigateSettingsBack, onExitApp, onShowExitToast)
                } else true
            }
            is KeyRouterAction.ToggleOverlay -> {
                if (isDown) {
                    mainHandler.removeCallbacks(okHoldRunnable)
                    browserViewModel.toggleOverlay()
                    cursorEngine.reset()
                }
                true
            }
            is KeyRouterAction.PageScroll -> {
                val target = cursorEngine.targetWebView
                if (target != null && isDown) cursorEngine.injectScroll(target, if (action.isUp) 1.0f else -1.0f)
                true
            }
            KeyRouterAction.ForwardToWebView,
            KeyRouterAction.ForwardToMedia,
            KeyRouterAction.FocusCompose,
            KeyRouterAction.PassThrough -> onSuperDispatch(event)
            KeyRouterAction.Consume -> true
        }
    }

    private fun handleCursorClick(event: KeyEvent, isDown: Boolean): Boolean {
        val target = cursorEngine.targetWebView
        val cursorView = cursorEngine.cursorView as? CursorView
        if (isDown) {
            if (event.repeatCount == 0) {
                okHoldTriggered = false
                lastTouchDownTime = SystemClock.uptimeMillis()
                cursorView?.setPressedState(true)
                mainHandler.removeCallbacks(okHoldRunnable)
                mainHandler.postDelayed(okHoldRunnable, 500L)
            }
        } else {
            mainHandler.removeCallbacks(okHoldRunnable)
            cursorView?.setPressedState(false)
            if (!okHoldTriggered && target != null) {
                val upTime = SystemClock.uptimeMillis()
                cursorEngine.injectTouchDown(target, lastTouchDownTime)
                cursorEngine.injectTouchUp(target, lastTouchDownTime, upTime)
            }
            okHoldTriggered = false
        }
        return true
    }

    private fun handleBackTarget(
        target: BackTarget,
        currentScreen: ScreenState,
        fullscreenVideoHolder: FullscreenVideoHolder?,
        onNavigateHome: () -> Unit,
        onNavigateSettingsBack: () -> Unit,
        onExitApp: () -> Unit,
        onShowExitToast: () -> Unit
    ): Boolean {
        return when (target) {
            BackTarget.DISMISS_KEYBOARD -> false
            BackTarget.DISMISS_DIALOG -> { browserViewModel.dismissActiveDialog(); true }
            BackTarget.DISMISS_OVERLAY -> {
                browserViewModel.setOverlayVisible(false)
                cursorEngine.reset()
                val tb = 80f * cursorEngine.density
                if (cursorEngine.cursorY <= tb) cursorEngine.updatePosition(cursorEngine.cursorX, tb + 16f * cursorEngine.density)
                true
            }
            BackTarget.EXIT_FULLSCREEN_VIDEO -> { fullscreenVideoHolder?.onHideCustomView(); true }
            BackTarget.EXIT_SCROLL_LOCK -> { cursorEngine.reset(); browserViewModel.setScrollLock(false); true }
            BackTarget.WEBVIEW_GO_BACK -> { browserViewModel.goBack(); true }
            BackTarget.NAVIGATE_HOME -> {
                if (currentScreen == ScreenState.SETTINGS) onNavigateSettingsBack()
                else { browserViewModel.cleanUpOnHome(); backExitGuard.reset(); onNavigateHome() }
                true
            }
            BackTarget.EXIT_APP_GUARD -> {
                when (backExitGuard.onBackPress(SystemClock.uptimeMillis())) {
                    BackExitGuard.Result.WARN_EXIT -> onShowExitToast()
                    BackExitGuard.Result.CONFIRMED_EXIT -> onExitApp()
                }
                true
            }
        }
    }
}
