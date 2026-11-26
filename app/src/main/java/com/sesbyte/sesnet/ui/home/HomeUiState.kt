package com.sesbyte.sesnet.ui.home

import com.sesbyte.sesnet.domain.QuickAccessItem

/**
 * State representing the Home screen (FR-01 to FR-06, FR-23, HFR-14, Section 4.3).
 */
data class HomeUiState(
    val tiles: List<QuickAccessItem> = emptyList(),
    val searchQuery: String = "",
    val searchSuggestions: List<QuickAccessItem> = emptyList(),
    val lastFocusedTileId: String? = null,
    val isLoading: Boolean = false,
    val showAddTileDialog: Boolean = false,
    val editingTile: QuickAccessItem? = null,
    val deleteConfirmTile: QuickAccessItem? = null,
    val contextMenuTile: QuickAccessItem? = null,
    val movingTile: QuickAccessItem? = null
)
