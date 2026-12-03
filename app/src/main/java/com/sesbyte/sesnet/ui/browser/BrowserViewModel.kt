package com.sesbyte.sesnet.ui.browser

import androidx.lifecycle.ViewModel
import com.sesbyte.sesnet.browser.BrowserController
import com.sesbyte.sesnet.browser.BrowserDialog
import com.sesbyte.sesnet.data.QuickAccessRepository
import com.sesbyte.sesnet.data.SessionRepository
import com.sesbyte.sesnet.data.SettingsRepository
import com.sesbyte.sesnet.domain.SearchEngine
import com.sesbyte.sesnet.domain.SiteCompatibilityProfile
import com.sesbyte.sesnet.domain.UrlResolution
import com.sesbyte.sesnet.domain.UrlResolver
import com.sesbyte.sesnet.domain.UserAgentMode
import com.sesbyte.sesnet.input.InputMode
import com.sesbyte.sesnet.platform.AppLauncher
import com.sesbyte.sesnet.platform.MotionPolicy
import com.sesbyte.sesnet.platform.SpeechInput
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel managing the BrowserScreen state, overlay visibility, and input mode (FR-08, FR-09, Section 4.3).
 */
class BrowserViewModel(
    val browserController: BrowserController,
    private val settingsRepository: SettingsRepository? = null,
    private val quickAccessRepository: QuickAccessRepository? = null,
    private val speechInput: SpeechInput? = null,
    private val appLauncher: AppLauncher? = null,
    private val sessionRepository: SessionRepository? = null,
    private val motionPolicy: MotionPolicy? = null,
    coroutineScope: CoroutineScope? = null
) : ViewModel() {

    companion object {
        val ZOOM_LEVELS = listOf(50, 75, 100, 125, 150, 175, 200, 250, 300)
    }

    private val scope = coroutineScope ?: CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private var timeoutJob: Job? = null
    private var currentSearchEngine: SearchEngine = SearchEngine.GOOGLE
    private var lastAppliedOrigin: String? = null
    private var lastControllerDialog: BrowserDialog? = null

    init {
        _uiState.update { it.copy(isVoiceInputAvailable = speechInput?.isAvailable == true) }
        scope.launch {
            browserController.state.collect { browserState ->
                val newUrl = browserState.url ?: ""
                val isAdded = checkIfInQuickAccess(newUrl)
                _uiState.update { current ->
                    val dialog = if (browserState.activeDialog != lastControllerDialog) {
                        lastControllerDialog = browserState.activeDialog
                        browserState.activeDialog
                    } else current.activeDialog
                    current.copy(
                        currentUrl = newUrl, title = browserState.title ?: "",
                        progress = browserState.progress, isLoading = browserState.isLoading,
                        isSecure = browserState.isSecure, canGoBack = browserState.canGoBack,
                        canGoForward = browserState.canGoForward, isFullscreenVideo = browserState.isFullscreen,
                        errorMessage = browserState.error, zoom = browserState.zoom,
                        activeDialog = dialog, isCurrentPageInQuickAccess = isAdded
                    )
                }

                val origin = SiteCompatibilityProfile.extractOrigin(newUrl)
                if (origin != null && origin.isNotBlank() && origin != lastAppliedOrigin && settingsRepository != null) {
                    lastAppliedOrigin = origin
                    val effective = settingsRepository.getEffectiveSiteSettings(origin)
                    browserController.setZoom(effective.zoomPercent)
                    browserController.setUserAgentMode(effective.userAgentMode)
                    _uiState.update { it.copy(zoom = effective.zoomPercent, userAgentMode = effective.userAgentMode) }
                }
                if (newUrl.isNotBlank()) {
                    sessionRepository?.updateSession(newUrl, _uiState.value.inputMode.name, browserState.zoom)
                }
            }
        }

        settingsRepository?.let { repo ->
            scope.launch {
                repo.settings.collect { settings ->
                    currentSearchEngine = settings.searchEngine
                    val reduce = motionPolicy?.shouldReduceMotion(settings.reduceMotion) ?: settings.reduceMotion
                    _uiState.update {
                        it.copy(overlayTimeoutSec = settings.overlayTimeoutSec, reduceMotion = reduce, showFirstRunHint = !settings.firstRunHintShown)
                    }
                }
            }
        }

        quickAccessRepository?.let { repo ->
            scope.launch {
                repo.tiles.collect {
                    val currentUrl = _uiState.value.currentUrl
                    _uiState.update { it.copy(isCurrentPageInQuickAccess = checkIfInQuickAccess(currentUrl)) }
                }
            }
        }
    }

    fun loadUrl(url: String) {
        setOverlayVisible(true)
        val handoff = appLauncher?.getNativeAppForUrl(url)
        if (handoff?.isMandatoryHandoff == true && appLauncher.launchApp(handoff.packageName, url)) {
            return
        }
        if (handoff != null && !handoff.isMandatoryHandoff) {
            _uiState.update {
                it.copy(activeDialog = BrowserDialog.Confirm(
                    message = "Open in ${handoff.appName} app?",
                    onConfirm = { appLauncher.launchApp(handoff.packageName, url); _uiState.update { s -> s.copy(activeDialog = null) } },
                    onCancel = { _uiState.update { s -> s.copy(activeDialog = null) } }
                ))
            }
        }
        browserController.loadUrl(url)
    }

    fun goBack(): Boolean { userInteracted(); return browserController.goBack() }
    fun goForward(): Boolean { userInteracted(); return browserController.goForward() }
    fun reload() { userInteracted(); browserController.reload() }
    fun stopLoading() { userInteracted(); browserController.stopLoading() }

    fun setOverlayVisible(visible: Boolean) {
        if (!visible) isOverlayHoverLocked = false
        _uiState.update { it.copy(isOverlayVisible = visible, isScrollLocked = if (visible) false else it.isScrollLocked) }
        if (visible) resetOverlayTimeout() else timeoutJob?.cancel()
    }

    fun toggleOverlay() = setOverlayVisible(!_uiState.value.isOverlayVisible)

    fun setInputMode(mode: InputMode) {
        userInteracted()
        _uiState.update { it.copy(inputMode = mode, isScrollLocked = false) }
    }

    fun toggleInputMode() {
        userInteracted()
        val next = if (_uiState.value.inputMode == InputMode.POINTER) InputMode.FOCUS else InputMode.POINTER
        val msg = if (next == InputMode.POINTER) "Pointer mode: D-pad moves cursor" else "Focus mode: D-pad moves between links"
        _uiState.update { it.copy(inputMode = next, isScrollLocked = false, modeIndicatorMessage = msg) }
    }

    fun setScrollLock(locked: Boolean) {
        userInteracted()
        val s = _uiState.value
        val next = locked && s.inputMode == InputMode.POINTER && !s.isFullscreenVideo
        if (s.isScrollLocked == next) return
        val msg = if (next) "Scroll lock ON: D-pad scrolls here • Back unlocks" else "Pointer mode: D-pad moves cursor"
        _uiState.update { it.copy(isScrollLocked = next, modeIndicatorMessage = msg) }
    }

    fun toggleScrollLock() = setScrollLock(!_uiState.value.isScrollLocked)

    fun dismissKeyLegend() = _uiState.update { it.copy(isKeyLegendOpen = false) }
    fun clearModeIndicatorMessage() { _uiState.update { it.copy(modeIndicatorMessage = null) } }
    fun showKeyLegend() = _uiState.update { it.copy(isKeyLegendOpen = true) }
    fun dismissFirstRunHint() {
        _uiState.update { it.copy(showFirstRunHint = false) }
        scope.launch { settingsRepository?.updateSettings { it.copy(firstRunHintShown = true) } }
    }

    fun cycleZoom() {
        userInteracted()
        val currentZoom = _uiState.value.zoom
        val idx = ZOOM_LEVELS.indexOf(currentZoom)
        val nextZoom = if (idx in 0 until ZOOM_LEVELS.lastIndex) ZOOM_LEVELS[idx + 1] else 100
        browserController.setZoom(nextZoom)
        _uiState.update { it.copy(zoom = nextZoom) }
        val origin = SiteCompatibilityProfile.extractOrigin(_uiState.value.currentUrl)
        if (origin != null && origin.isNotBlank() && settingsRepository != null) {
            scope.launch { settingsRepository.updateSiteSettings(origin) { it.copy(zoomPercent = nextZoom) } }
        }
    }

    fun cycleUserAgentMode() {
        userInteracted()
        val modes = UserAgentMode.values()
        val currentMode = _uiState.value.userAgentMode
        val nextMode = modes[(currentMode.ordinal + 1) % modes.size]
        browserController.setUserAgentMode(nextMode)
        _uiState.update { it.copy(userAgentMode = nextMode) }
        val origin = SiteCompatibilityProfile.extractOrigin(_uiState.value.currentUrl)
        if (origin != null && origin.isNotBlank() && settingsRepository != null) {
            scope.launch { settingsRepository.updateSiteSettings(origin) { it.copy(userAgentMode = nextMode) } }
        }
        browserController.reload()
    }

    fun dismissActiveDialog() {
        browserController.dismissActiveDialog(); lastControllerDialog = null
        _uiState.update { it.copy(activeDialog = null) }
    }

    fun startVoiceInput(onRequestPermission: () -> Unit) {
        userInteracted()
        val speech = speechInput ?: return
        if (!speech.isAvailable) return
        _uiState.update { it.copy(isVoiceListening = true) }
        speech.startListening(
            onResult = { text -> _uiState.update { it.copy(isVoiceListening = false) }; if (text.isNotBlank()) onUrlSubmitted(text) },
            onError = { _uiState.update { it.copy(isVoiceListening = false) } }
        )
    }

    fun stopVoiceInput() { userInteracted(); speechInput?.stopListening(); _uiState.update { it.copy(isVoiceListening = false) } }

    fun restoreSession(url: String, zoom: Int, mode: String) {
        val parsed = try { InputMode.valueOf(mode) } catch (_: Exception) { InputMode.POINTER }
        _uiState.update { it.copy(currentUrl = url, zoom = zoom, inputMode = parsed) }
        browserController.restoreSession(url, zoom, UserAgentMode.AUTO)
    }

    fun clearSession() { scope.launch { sessionRepository?.updateSession(null, _uiState.value.inputMode.name, _uiState.value.zoom) } }

    fun cleanUpOnHome() {
        browserController.clearOnHome(); clearSession()
        _uiState.update { it.copy(currentUrl = "", title = "", progress = 0, isLoading = false, canGoBack = false, canGoForward = false, isScrollLocked = false, activeDialog = null) }
    }

    fun onUrlSubmitted(input: String) {
        userInteracted()
        when (val res = UrlResolver.resolve(input, currentSearchEngine)) {
            is UrlResolution.Url -> loadUrl(res.url)
            is UrlResolution.Search -> loadUrl(res.queryUrl)
            is UrlResolution.Blocked -> { /* Blocked scheme ignored */ }
        }
        setOverlayVisible(false)
    }

    fun addCurrentPageToQuickAccess() {
        userInteracted()
        val url = _uiState.value.currentUrl.ifBlank { return }
        val title = _uiState.value.title.ifBlank { url }
        scope.launch {
            quickAccessRepository?.addTile(title = title, url = url)
            _uiState.update { it.copy(isCurrentPageInQuickAccess = true) }
        }
    }

    private var isOverlayHoverLocked = false

    fun keepOverlayActive(keep: Boolean) {
        if (isOverlayHoverLocked == keep) return
        isOverlayHoverLocked = keep
        if (keep) {
            timeoutJob?.cancel()
            _uiState.update { it.copy(isOverlayVisible = true) }
        } else {
            resetOverlayTimeout()
        }
    }

    fun userInteracted() = resetOverlayTimeout()

    public override fun onCleared() { super.onCleared(); speechInput?.destroy(); timeoutJob?.cancel(); scope.cancel() }

    private fun resetOverlayTimeout() {
        timeoutJob?.cancel()
        if (isOverlayHoverLocked) return
        val timeoutSec = _uiState.value.overlayTimeoutSec
        if (timeoutSec > 0 && _uiState.value.isOverlayVisible) {
            timeoutJob = scope.launch {
                delay(timeoutSec * 1000L)
                _uiState.update { it.copy(isOverlayVisible = false) }
            }
        }
    }

    private fun checkIfInQuickAccess(url: String): Boolean {
        if (url.isBlank()) return false
        val origin = SiteCompatibilityProfile.extractOrigin(url)
        val tiles = quickAccessRepository?.tiles?.value ?: return false
        return tiles.any { it.url == url || (origin != null && origin.isNotBlank() && it.origin == origin) }
    }
}
