package com.sesbyte.sesnet.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.sesbyte.sesnet.browser.DownloadPlugin
import com.sesbyte.sesnet.data.DownloadRepository
import com.sesbyte.sesnet.domain.DownloadItem
import com.sesbyte.sesnet.domain.QuickAccessItem
import com.sesbyte.sesnet.domain.TileRules
import com.sesbyte.sesnet.ui.common.AddEditTileDialog
import com.sesbyte.sesnet.ui.common.ConfirmDialog
import com.sesbyte.sesnet.ui.common.ThemeTokens
import com.sesbyte.sesnet.ui.common.TileContextMenu
import com.sesbyte.sesnet.ui.download.DownloadsViewerDialog
import com.sesbyte.sesnet.ui.download.FilePreviewDialog
import kotlinx.coroutines.launch

/**
 * TVBrowse Home screen with search bar, adaptive grid, tile management and downloads (FR-01 to FR-06).
 */
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToBrowser: (url: String) -> Unit,
    modifier: Modifier = Modifier,
    downloadRepository: DownloadRepository? = null,
    downloadPlugin: DownloadPlugin? = null
) {
    val uiState by viewModel.uiState.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    var isDownloadsOpen by remember { mutableStateOf(false) }
    var previewingItem by remember { mutableStateOf<DownloadItem?>(null) }
    val downloadsList by (downloadRepository?.downloads?.collectAsState() ?: remember { mutableStateOf(emptyList()) })
    val activeDownloadsMap by (downloadPlugin?.activeDownloads?.collectAsState() ?: remember { mutableStateOf(emptyMap()) })
    val mergedDownloads = remember(downloadsList, activeDownloadsMap) {
        if (activeDownloadsMap.isEmpty()) downloadsList
        else downloadsList.map { activeDownloadsMap[it.id] ?: it }
    }

    LaunchedEffect(Unit) {
        viewModel.navigationEvents.collect { event ->
            when (event) {
                is HomeNavigationEvent.OpenBrowser -> onNavigateToBrowser(event.url)
            }
        }
    }

    HomeScreenContent(
        uiState = uiState,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onSearchSubmitted = viewModel::submitSearch,
        onSuggestionClicked = viewModel::onSuggestionClicked,
        onTileFocused = viewModel::onTileFocused,
        onTileClicked = { tile ->
            if (uiState.movingTile != null) viewModel.onExitMoveMode() else viewModel.onTileClicked(tile)
        },
        onTileLongClicked = viewModel::onTileLongClicked,
        onAddTileClicked = viewModel::onAddTileClicked,
        onOpenDownloads = { isDownloadsOpen = true },
        onEditTile = viewModel::onEditTileClicked,
        onDeleteTile = viewModel::onDeleteTileClicked,
        onMoveTile = viewModel::onEnterMoveMode,
        onSaveTile = viewModel::saveTile,
        onDismissAddDialog = viewModel::onDismissAddTileDialog,
        onDismissEditDialog = viewModel::onDismissEditTileDialog,
        onDismissContextMenu = viewModel::onDismissContextMenu,
        onConfirmDelete = viewModel::onConfirmDelete,
        onDismissDeleteConfirm = viewModel::onDismissDeleteConfirm,
        onExitMoveMode = viewModel::onExitMoveMode,
        onReorderTile = viewModel::onMoveTile,
        modifier = modifier
    )

    if (isDownloadsOpen) {
        DownloadsViewerDialog(
            downloads = mergedDownloads,
            onOpenFile = { previewingItem = it },
            onDeleteFile = { item -> coroutineScope.launch { downloadPlugin?.deleteDownload(item.id) } },
            onCancelDownload = { item -> downloadPlugin?.cancelDownload(item.id) },
            onDismiss = { isDownloadsOpen = false }
        )
    }

    previewingItem?.let { item ->
        FilePreviewDialog(
            item = item,
            onDismiss = { previewingItem = null }
        )
    }
}

/**
 * Stateless Home screen content composable for testing and previews.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeScreenContent(
    uiState: HomeUiState,
    onSearchQueryChanged: (String) -> Unit,
    onSearchSubmitted: (String) -> Unit,
    onSuggestionClicked: (QuickAccessItem) -> Unit,
    onTileFocused: (String) -> Unit,
    onTileClicked: (QuickAccessItem) -> Unit,
    onTileLongClicked: (QuickAccessItem) -> Unit,
    onAddTileClicked: () -> Unit,
    onOpenDownloads: () -> Unit = {},
    onEditTile: (QuickAccessItem) -> Unit,
    onDeleteTile: (QuickAccessItem) -> Unit,
    onMoveTile: (QuickAccessItem) -> Unit,
    onSaveTile: (title: String, url: String, editingTileId: String?) -> TileRules.ValidationResult,
    onDismissAddDialog: () -> Unit,
    onDismissEditDialog: () -> Unit,
    onDismissContextMenu: () -> Unit,
    onConfirmDelete: (QuickAccessItem) -> Unit,
    onDismissDeleteConfirm: () -> Unit,
    onExitMoveMode: () -> Unit,
    onReorderTile: (fromIndex: Int, toIndex: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val searchFocusRequester = remember { FocusRequester() }
    val tileFocusRequesters = remember { mutableMapOf<String, FocusRequester>() }

    LaunchedEffect(Unit) {
        val targetTileId = uiState.lastFocusedTileId
        if (targetTileId != null && tileFocusRequesters.containsKey(targetTileId)) {
            tileFocusRequesters[targetTileId]?.requestFocus()
        } else {
            searchFocusRequester.requestFocus()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ThemeTokens.Background)
            .padding(horizontal = ThemeTokens.OverscanHorizontalDp, vertical = ThemeTokens.OverscanVerticalDp)
            .padding(top = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(text = "SesNet", fontSize = ThemeTokens.TitleSize, fontWeight = FontWeight.Bold, color = ThemeTokens.TextPrimary)
            if (uiState.movingTile != null) {
                Spacer(modifier = Modifier.weight(1f))
                Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(ThemeTokens.SurfaceVariant).padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(text = "Move mode: Press OK to place '${uiState.movingTile.title}'", fontSize = ThemeTokens.CaptionSize, fontWeight = FontWeight.Medium, color = ThemeTokens.FocusRing)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        HomeSearchBar(
            query = uiState.searchQuery,
            onQueryChange = onSearchQueryChanged,
            onSearchSubmitted = onSearchSubmitted,
            suggestions = uiState.searchSuggestions,
            onSuggestionClicked = onSuggestionClicked,
            focusRequester = searchFocusRequester
        )

        Spacer(modifier = Modifier.height(28.dp))

        Text(text = "Quick access", fontSize = ThemeTokens.HeadlineSize, fontWeight = FontWeight.SemiBold, color = ThemeTokens.TextPrimary)
        Spacer(modifier = Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 32.dp),
            modifier = Modifier.fillMaxWidth().weight(1f)
        ) {
            itemsIndexed(items = uiState.tiles, key = { _, item -> item.id }) { index, tile ->
                val isMoving = uiState.movingTile?.id == tile.id
                val requester = tileFocusRequesters.getOrPut(tile.id) { FocusRequester() }

                TvTile(
                    tile = tile,
                    onClick = {
                        if (uiState.movingTile != null) {
                            if (isMoving) onExitMoveMode()
                            else {
                                val fromIdx = uiState.tiles.indexOfFirst { it.id == uiState.movingTile.id }
                                if (fromIdx >= 0) onReorderTile(fromIdx, index)
                            }
                        } else onTileClicked(tile)
                    },
                    onLongClick = { onTileLongClicked(tile) },
                    onEdit = { onEditTile(tile) },
                    onDelete = { onDeleteTile(tile) },
                    onMove = { onMoveTile(tile) },
                    isMoving = isMoving,
                    modifier = Modifier
                        .focusRequester(requester)
                        .onFocusChanged { state -> if (state.isFocused) onTileFocused(tile.id) }
                )
            }

            if (uiState.movingTile == null) {
                item(key = "downloads_tile") {
                    TvDownloadsTile(onClick = onOpenDownloads)
                }
            }

            if (uiState.tiles.size < TileRules.SOFT_CAP_TILES && uiState.movingTile == null) {
                item(key = "add_website_tile") {
                    TvAddTile(onClick = onAddTileClicked)
                }
            }
        }
    }

    if (uiState.showAddTileDialog) {
        AddEditTileDialog(existingTiles = uiState.tiles, onSave = { title, url -> onSaveTile(title, url, null) }, onDismiss = onDismissAddDialog)
    }

    if (uiState.editingTile != null) {
        AddEditTileDialog(existingTiles = uiState.tiles, editingTile = uiState.editingTile, onSave = { title, url -> onSaveTile(title, url, uiState.editingTile.id) }, onDismiss = onDismissEditDialog)
    }

    if (uiState.deleteConfirmTile != null) {
        ConfirmDialog(
            title = "Delete tile?",
            message = "Are you sure you want to remove '${uiState.deleteConfirmTile.title}' from Quick access?",
            onConfirm = { onConfirmDelete(uiState.deleteConfirmTile) },
            onDismiss = onDismissDeleteConfirm
        )
    }

    if (uiState.contextMenuTile != null) {
        TileContextMenu(
            tile = uiState.contextMenuTile,
            onEdit = { onEditTile(uiState.contextMenuTile) },
            onDelete = { onDeleteTile(uiState.contextMenuTile) },
            onMove = { onMoveTile(uiState.contextMenuTile) },
            onDismiss = onDismissContextMenu
        )
    }
}
