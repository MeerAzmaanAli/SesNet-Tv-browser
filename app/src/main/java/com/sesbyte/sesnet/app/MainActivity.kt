package com.sesbyte.sesnet.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.sesbyte.sesnet.domain.Settings
import com.sesbyte.sesnet.ui.common.LocalReduceMotion
import com.sesbyte.sesnet.browser.FullscreenContainer
import com.sesbyte.sesnet.browser.FullscreenVideoHolder
import com.sesbyte.sesnet.input.BackExitGuard
import com.sesbyte.sesnet.input.BackTarget
import com.sesbyte.sesnet.input.CursorView
import com.sesbyte.sesnet.input.KeyMap
import com.sesbyte.sesnet.input.KeyRouter
import com.sesbyte.sesnet.input.KeyRouterAction
import com.sesbyte.sesnet.input.KeyRouterUiState
import com.sesbyte.sesnet.input.ScreenState
import com.sesbyte.sesnet.ui.browser.BrowserScreen
import androidx.lifecycle.lifecycleScope
import com.sesbyte.sesnet.BuildConfig
import com.sesbyte.sesnet.ui.browser.BrowserViewModel
import com.sesbyte.sesnet.ui.home.HomeScreen
import com.sesbyte.sesnet.ui.home.HomeViewModel
import com.sesbyte.sesnet.ui.settings.SettingsScreen
import com.sesbyte.sesnet.ui.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Single Activity hosting TVBrowse (D-004, SP-0, Section 4.3).
 *
 * Implements:
 * - Single-Activity architecture hosting Home, Browser, and Settings screens
 * - Hardware remote key routing through [KeyRouter]
 * - WebView lifecycle management and cookie flush on pause/stop (HFR-08, HFR-10)
 */
class MainActivity : ComponentActivity() {

    private lateinit var container: AppContainer
    private lateinit var homeViewModel: HomeViewModel
    private lateinit var browserViewModel: BrowserViewModel
    private lateinit var settingsViewModel: SettingsViewModel

    private var currentScreen by mutableStateOf(ScreenState.HOME)
    private var previousScreen by mutableStateOf(ScreenState.HOME)
    private var fullscreenContainer: FullscreenContainer? = null
    private var fullscreenVideoHolder: FullscreenVideoHolder? = null
    private var lastTouchDownTime: Long = 0L
    private val backExitGuard = BackExitGuard()

    private val requestVoicePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) browserViewModel.startVoiceInput(onRequestPermission = {})
    }

    private fun handleVoiceInputRequested() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            browserViewModel.startVoiceInput(onRequestPermission = {})
        } else {
            requestVoicePermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        container = (application as TVBrowseApplication).appContainer
        container.webViewHolder.attachActivity(this)
        resources.displayMetrics.let { dm ->
            container.cursorEngine.density = dm.density
            container.cursorEngine.screenWidth = dm.widthPixels.toFloat()
            container.cursorEngine.screenHeight = dm.heightPixels.toFloat()
        }

        homeViewModel = HomeViewModel(container.quickAccessRepository, container.settingsRepository)
        browserViewModel = BrowserViewModel(
            container.browserController, container.settingsRepository, container.quickAccessRepository,
            container.speechInput, container.appLauncher, container.sessionRepository, motionPolicy = container.motionPolicy
        )
        settingsViewModel = SettingsViewModel(container.settingsRepository, container.browserController, versionName = BuildConfig.VERSION_NAME)

        val videoContainer = FullscreenContainer(this).apply {
            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        }.also { fullscreenContainer = it }
        fullscreenVideoHolder = FullscreenVideoHolder(this, videoContainer) { isFs -> container.browserController.setFullscreen(isFs) }
        container.browserController.setCustomViewCallbacks(
            onShow = { view, callback -> fullscreenVideoHolder?.onShowCustomView(view, callback) },
            onHide = { fullscreenVideoHolder?.onHideCustomView() }
        )

        setContent {
            val settings by container.settingsRepository.settings.collectAsState(initial = Settings())
            val reduceMotion = container.motionPolicy.shouldReduceMotion(settings.reduceMotion)
            CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
                when (currentScreen) {
                    ScreenState.HOME -> {
                        HomeScreen(
                            viewModel = homeViewModel, downloadRepository = container.downloadRepository, downloadPlugin = container.downloadPlugin,
                            onNavigateToBrowser = { url ->
                                val handoff = container.appLauncher.getNativeAppForUrl(url)
                                if (handoff?.isMandatoryHandoff != true || !container.appLauncher.launchApp(handoff.packageName, url)) {
                                    browserViewModel.loadUrl(url); backExitGuard.reset(); currentScreen = ScreenState.BROWSER
                                }
                            }
                        )
                    }
                    ScreenState.BROWSER -> {
                        BrowserScreen(
                            viewModel = browserViewModel,
                            webViewHolder = container.webViewHolder,
                            cursorEngine = container.cursorEngine,
                            fullscreenContainer = fullscreenContainer,
                            downloadPlugin = container.downloadPlugin,
                            downloadRepository = container.downloadRepository,
                            onNavigateHome = {
                                browserViewModel.cleanUpOnHome(); backExitGuard.reset(); currentScreen = ScreenState.HOME
                            },
                            onNavigateSettings = {
                                settingsViewModel.setCurrentOrigin(browserViewModel.uiState.value.currentUrl)
                                previousScreen = ScreenState.BROWSER; currentScreen = ScreenState.SETTINGS
                            },
                            onStartVoiceInput = { handleVoiceInputRequested() }
                        )
                    }
                    ScreenState.SETTINGS -> {
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onNavigateBack = { currentScreen = previousScreen }
                        )
                    }
                }
            }
        }

        val viewUrl = ViewIntentResolver.extractUrl(intent)
        if (viewUrl != null) {
            browserViewModel.loadUrl(viewUrl)
            currentScreen = ScreenState.BROWSER
        } else if (savedInstanceState != null) {
            val lastSession = container.sessionRepository.session.value
            if (!lastSession.lastUrl.isNullOrBlank()) {
                browserViewModel.restoreSession(lastSession.lastUrl, lastSession.zoom, lastSession.mode)
                currentScreen = ScreenState.BROWSER
            }
        }
        lifecycleScope.launch {
            container.siteDataManager.executePendingClearIfNeeded(
                isPendingClear = { container.settingsRepository.settings.value.pendingClear },
                onClearCompleted = { container.settingsRepository.updateSettings { it.copy(pendingClear = false) } },
                webView = container.webViewHolder.webView
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val viewUrl = ViewIntentResolver.extractUrl(intent)
        if (viewUrl != null) {
            browserViewModel.loadUrl(viewUrl)
            backExitGuard.reset()
            currentScreen = ScreenState.BROWSER
        }
    }

    override fun onResume() {
        super.onResume()
        container.webViewHolder.attachActivity(this)
        if (container.accessibilityDetector.isTalkBackActive()) {
            browserViewModel.setInputMode(com.sesbyte.sesnet.input.InputMode.FOCUS)
        }
    }
    override fun onPause() { super.onPause(); container.siteDataManager.flushCookies(); lifecycleScope.launch(Dispatchers.IO) { container.preferencesStore.flush() } }
    override fun onStop() {
        super.onStop()
        container.siteDataManager.flushCookies()
        lifecycleScope.launch(Dispatchers.IO) { container.preferencesStore.flush() }
        if (container.settingsRepository.settings.value.clearOnExit) {
            lifecycleScope.launch { container.siteDataManager.executeClearOnExit({ p -> container.settingsRepository.updateSettings { it.copy(pendingClear = p) } }, container.webViewHolder.webView) }
        }
        container.webViewHolder.detachActivity(applicationContext)
    }
    override fun onDestroy() { super.onDestroy(); container.webViewHolder.detachActivity(applicationContext) }

    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        browserViewModel.userInteracted()
        val isDown = event.action == KeyEvent.ACTION_DOWN
        if (!isDown && KeyMap.isDirectional(event.keyCode)) {
            container.cursorEngine.onDirectionKeyUp(KeyMap.toDirectionMask(event.keyCode))
        }
        val browserState = browserViewModel.uiState.value
        val liveCanGoBack = container.webViewHolder.webView?.canGoBack() == true
        val uiState = KeyRouterUiState(
            screen = currentScreen,
            isKeyboardVisible = false,
            isDialogOpen = browserState.activeDialog != null,
            isOverlayVisible = browserState.isOverlayVisible,
            isFullscreenVideo = browserState.isFullscreenVideo,
            canWebViewGoBack = liveCanGoBack || browserState.canGoBack,
            inputMode = browserState.inputMode
        )

        val action = KeyRouter.route(event.keyCode, isDown = isDown, uiState = uiState)
        return when (action) {
            is KeyRouterAction.MoveCursor -> {
                if (isDown) container.cursorEngine.onDirectionKeyDown(action.directionMask)
                else container.cursorEngine.onDirectionKeyUp(action.directionMask)
                true
            }
            is KeyRouterAction.CursorClick -> {
                val target = container.cursorEngine.targetWebView
                val cursorView = container.cursorEngine.cursorView as? CursorView
                cursorView?.setPressedState(isDown)
                if (target != null) {
                    if (isDown) {
                        if (event.repeatCount == 0) {
                            lastTouchDownTime = SystemClock.uptimeMillis()
                            container.cursorEngine.injectTouchDown(target, lastTouchDownTime)
                        }
                    } else {
                        container.cursorEngine.injectTouchUp(target, lastTouchDownTime)
                    }
                }
                true
            }
            is KeyRouterAction.HandleBack -> {
                if (isDown) handleBackTarget(action.target) else true
            }
            is KeyRouterAction.ToggleOverlay -> {
                if (isDown) { browserViewModel.toggleOverlay(); container.cursorEngine.reset() }
                true
            }
            is KeyRouterAction.PageScroll -> {
                val target = container.cursorEngine.targetWebView
                if (target != null && isDown) {
                    val delta = if (action.isUp) 1.0f else -1.0f
                    container.cursorEngine.injectScroll(target, delta)
                }
                true
            }
            KeyRouterAction.ForwardToWebView,
            KeyRouterAction.ForwardToMedia,
            KeyRouterAction.FocusCompose,
            KeyRouterAction.PassThrough -> {
                super.dispatchKeyEvent(event)
            }
            KeyRouterAction.Consume -> true
        }
    }

    private fun handleBackTarget(target: BackTarget): Boolean {
        return when (target) {
            BackTarget.DISMISS_KEYBOARD -> false
            BackTarget.DISMISS_DIALOG -> { browserViewModel.dismissActiveDialog(); true }
            BackTarget.DISMISS_OVERLAY -> {
                browserViewModel.setOverlayVisible(false)
                container.cursorEngine.reset()
                val tb = 80f * container.cursorEngine.density
                if (container.cursorEngine.cursorY <= tb) container.cursorEngine.updatePosition(container.cursorEngine.cursorX, tb + 16f * container.cursorEngine.density)
                true
            }
            BackTarget.EXIT_FULLSCREEN_VIDEO -> { fullscreenVideoHolder?.onHideCustomView(); true }
            BackTarget.WEBVIEW_GO_BACK -> { browserViewModel.goBack(); true }
            BackTarget.NAVIGATE_HOME -> {
                if (currentScreen == ScreenState.SETTINGS) currentScreen = previousScreen
                else { browserViewModel.cleanUpOnHome(); backExitGuard.reset(); currentScreen = ScreenState.HOME }
                true
            }
            BackTarget.EXIT_APP_GUARD -> {
                when (backExitGuard.onBackPress(SystemClock.uptimeMillis())) {
                    BackExitGuard.Result.WARN_EXIT -> Toast.makeText(this, "Press BACK again to exit", Toast.LENGTH_SHORT).show()
                    BackExitGuard.Result.CONFIRMED_EXIT -> finish()
                }
                true
            }
        }
    }
}
