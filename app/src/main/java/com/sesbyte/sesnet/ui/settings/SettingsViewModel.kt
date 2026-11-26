package com.sesbyte.sesnet.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sesbyte.sesnet.browser.BrowserController
import com.sesbyte.sesnet.data.SettingsRepository
import com.sesbyte.sesnet.domain.CursorColor
import com.sesbyte.sesnet.domain.CursorSize
import com.sesbyte.sesnet.domain.SearchEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel managing user preferences and data controls in Settings (Section 4.3, FR-16, FR-20).
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val browserController: BrowserController? = null,
    currentOrigin: String? = null,
    versionName: String = "1.0.0"
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            versionName = versionName,
            currentOrigin = currentOrigin
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { s ->
                _uiState.update { current ->
                    current.copy(
                        searchEngine = s.searchEngine,
                        cursorSize = s.cursorSize,
                        cursorSpeed = s.cursorSpeed,
                        cursorColor = s.cursorColor,
                        accelerationOn = s.accelerationOn,
                        overlayTimeoutSec = s.overlayTimeoutSec,
                        defaultZoom = s.defaultZoom,
                        thirdPartyCookies = s.thirdPartyCookies,
                        clearOnExit = s.clearOnExit,
                        reduceMotion = s.reduceMotion,
                        highContrast = s.highContrast
                    )
                }
            }
        }
    }

    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch { settingsRepository.updateSettings { it.copy(searchEngine = engine) } }
    }

    fun setCursorSize(size: CursorSize) {
        viewModelScope.launch { settingsRepository.updateSettings { it.copy(cursorSize = size) } }
    }

    fun setCursorSpeed(speed: Int) {
        val clamped = speed.coerceIn(1, 5)
        viewModelScope.launch { settingsRepository.updateSettings { it.copy(cursorSpeed = clamped) } }
    }

    fun setCursorColor(color: CursorColor) {
        viewModelScope.launch { settingsRepository.updateSettings { it.copy(cursorColor = color) } }
    }

    fun setAccelerationOn(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateSettings { it.copy(accelerationOn = enabled) } }
    }

    fun setOverlayTimeout(seconds: Int) {
        val clamped = seconds.coerceIn(0, 60)
        viewModelScope.launch { settingsRepository.updateSettings { it.copy(overlayTimeoutSec = clamped) } }
    }

    fun setDefaultZoom(zoom: Int) {
        val clamped = zoom.coerceIn(50, 300)
        viewModelScope.launch { settingsRepository.updateSettings { it.copy(defaultZoom = clamped) } }
    }

    fun setThirdPartyCookies(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateSettings { it.copy(thirdPartyCookies = enabled) } }
    }

    fun setClearOnExit(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateSettings { it.copy(clearOnExit = enabled) } }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateSettings { it.copy(reduceMotion = enabled) } }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateSettings { it.copy(highContrast = enabled) } }
    }

    fun setStatusMessage(message: String?) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun setCurrentOrigin(origin: String?) {
        _uiState.update { it.copy(currentOrigin = origin) }
    }

    fun showClearSiteDialog() {
        _uiState.update { it.copy(activeClearDialog = ClearDialogType.CLEAR_SITE) }
    }

    fun showClearCacheDialog() {
        _uiState.update { it.copy(activeClearDialog = ClearDialogType.CLEAR_CACHE) }
    }

    fun showClearAllDialog() {
        _uiState.update { it.copy(activeClearDialog = ClearDialogType.CLEAR_ALL) }
    }

    fun dismissClearDialog() {
        _uiState.update { it.copy(activeClearDialog = null) }
    }

    fun confirmClearSite() {
        val origin = _uiState.value.currentOrigin
        if (origin != null) {
            browserController?.clearSiteData(origin)
            _uiState.update { it.copy(activeClearDialog = null, statusMessage = "Cleared data for $origin") }
        } else {
            dismissClearDialog()
        }
    }

    fun confirmClearCache() {
        browserController?.clearCache()
        _uiState.update { it.copy(activeClearDialog = null, statusMessage = "Browser cache cleared") }
    }

    fun confirmClearAll() {
        browserController?.clearAllData()
        _uiState.update { it.copy(activeClearDialog = null, statusMessage = "All browsing data cleared") }
    }

    fun openAboutDialog() {
        _uiState.update { it.copy(isAboutDialogOpen = true) }
    }

    fun dismissAboutDialog() {
        _uiState.update { it.copy(isAboutDialogOpen = false) }
    }

    fun openKnownLimits() {
        _uiState.update { it.copy(isKnownLimitsOpen = true, isAboutDialogOpen = false) }
    }

    fun dismissKnownLimits() {
        _uiState.update { it.copy(isKnownLimitsOpen = false) }
    }
}
