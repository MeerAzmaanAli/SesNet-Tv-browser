package com.sesbyte.sesnet.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sesbyte.sesnet.data.QuickAccessRepository
import com.sesbyte.sesnet.data.SettingsRepository
import com.sesbyte.sesnet.domain.QuickAccessItem
import com.sesbyte.sesnet.domain.TileRules
import com.sesbyte.sesnet.domain.UrlResolution
import com.sesbyte.sesnet.domain.UrlResolver
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel managing Home screen tiles, search, dialogs, and move mode (FR-01 to FR-06, Section 4.3).
 */
class HomeViewModel(
    private val quickAccessRepository: QuickAccessRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _navigationEvents = MutableSharedFlow<HomeNavigationEvent>()
    val navigationEvents: SharedFlow<HomeNavigationEvent> = _navigationEvents.asSharedFlow()

    init {
        viewModelScope.launch {
            quickAccessRepository.tiles.collect { tilesList ->
                val currentQuery = _uiState.value.searchQuery
                val updatedSuggestions = if (currentQuery.isBlank()) {
                    emptyList()
                } else {
                    val q = currentQuery.trim()
                    tilesList.filter { tile ->
                        tile.title.contains(q, ignoreCase = true) ||
                            tile.url.contains(q, ignoreCase = true)
                    }
                }
                _uiState.value = _uiState.value.copy(
                    tiles = tilesList,
                    searchSuggestions = updatedSuggestions
                )
            }
        }
    }

    fun onSearchQueryChanged(newQuery: String) {
        val suggestions = if (newQuery.isBlank()) {
            emptyList()
        } else {
            val q = newQuery.trim()
            _uiState.value.tiles.filter { tile ->
                tile.title.contains(q, ignoreCase = true) ||
                    tile.url.contains(q, ignoreCase = true)
            }
        }
        _uiState.value = _uiState.value.copy(
            searchQuery = newQuery,
            searchSuggestions = suggestions
        )
    }

    fun onSuggestionClicked(tile: QuickAccessItem) {
        onTileClicked(tile)
    }

    fun onTileFocused(tileId: String) {
        _uiState.value = _uiState.value.copy(lastFocusedTileId = tileId)
    }

    fun submitSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return

        val searchEngine = settingsRepository.settings.value.searchEngine
        when (val resolution = UrlResolver.resolve(trimmed, searchEngine)) {
            is UrlResolution.Url -> {
                viewModelScope.launch {
                    _navigationEvents.emit(HomeNavigationEvent.OpenBrowser(resolution.url))
                }
            }
            is UrlResolution.Search -> {
                viewModelScope.launch {
                    _navigationEvents.emit(HomeNavigationEvent.OpenBrowser(resolution.queryUrl))
                }
            }
            is UrlResolution.Blocked -> {
                // Blocked or malicious schemes are rejected (NFR-S3)
            }
        }
    }

    fun onTileClicked(tile: QuickAccessItem) {
        viewModelScope.launch {
            _navigationEvents.emit(HomeNavigationEvent.OpenBrowser(tile.url))
        }
    }

    fun onAddTileClicked() {
        _uiState.value = _uiState.value.copy(showAddTileDialog = true)
    }

    fun onDismissAddTileDialog() {
        _uiState.value = _uiState.value.copy(showAddTileDialog = false)
    }

    fun onTileLongClicked(tile: QuickAccessItem) {
        _uiState.value = _uiState.value.copy(contextMenuTile = tile)
    }

    fun onDismissContextMenu() {
        _uiState.value = _uiState.value.copy(contextMenuTile = null)
    }

    fun onEditTileClicked(tile: QuickAccessItem) {
        _uiState.value = _uiState.value.copy(contextMenuTile = null, editingTile = tile)
    }

    fun onDismissEditTileDialog() {
        _uiState.value = _uiState.value.copy(editingTile = null)
    }

    fun onDeleteTileClicked(tile: QuickAccessItem) {
        _uiState.value = _uiState.value.copy(contextMenuTile = null, deleteConfirmTile = tile)
    }

    fun onDismissDeleteConfirm() {
        _uiState.value = _uiState.value.copy(deleteConfirmTile = null)
    }

    fun onConfirmDelete(tile: QuickAccessItem) {
        viewModelScope.launch {
            quickAccessRepository.removeTile(tile.id)
            _uiState.value = _uiState.value.copy(deleteConfirmTile = null)
        }
    }

    fun onEnterMoveMode(tile: QuickAccessItem) {
        _uiState.value = _uiState.value.copy(contextMenuTile = null, movingTile = tile)
    }

    fun onExitMoveMode() {
        _uiState.value = _uiState.value.copy(movingTile = null)
    }

    fun onMoveTile(fromIndex: Int, toIndex: Int) {
        viewModelScope.launch {
            quickAccessRepository.moveTile(fromIndex, toIndex)
        }
    }

    fun saveTile(title: String, url: String, editingTileId: String? = null): TileRules.ValidationResult {
        val validation = TileRules.validate(title, url, _uiState.value.tiles, editingTileId)
        if (validation is TileRules.ValidationResult.Valid) {
            viewModelScope.launch {
                if (editingTileId == null) {
                    quickAccessRepository.addTile(title, url)
                    _uiState.value = _uiState.value.copy(showAddTileDialog = false)
                } else {
                    quickAccessRepository.updateTile(editingTileId, title, url)
                    _uiState.value = _uiState.value.copy(editingTile = null)
                }
            }
        }
        return validation
    }
}
