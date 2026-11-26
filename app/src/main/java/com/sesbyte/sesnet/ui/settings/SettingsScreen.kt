package com.sesbyte.sesnet.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.sesbyte.sesnet.domain.CursorColor
import com.sesbyte.sesnet.domain.CursorSize
import com.sesbyte.sesnet.domain.SearchEngine
import com.sesbyte.sesnet.ui.common.ThemeTokens

/**
 * Settings Screen with large single-column rows for 10-foot TV UI (FR-16, FR-20, Section 4.5, 4.10).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    val actions = SettingsActions(
        onSearchEngineCycle = {
            viewModel.setSearchEngine(when (uiState.searchEngine) {
                SearchEngine.DUCK_DUCK_GO -> SearchEngine.GOOGLE
                SearchEngine.GOOGLE -> SearchEngine.BING
                else -> SearchEngine.DUCK_DUCK_GO
            })
        },
        onCursorSizeCycle = {
            viewModel.setCursorSize(when (uiState.cursorSize) {
                CursorSize.SMALL -> CursorSize.MEDIUM
                CursorSize.MEDIUM -> CursorSize.LARGE
                else -> CursorSize.SMALL
            })
        },
        onCursorSpeedCycle = {
            viewModel.setCursorSpeed(if (uiState.cursorSpeed >= 5) 1 else uiState.cursorSpeed + 1)
        },
        onCursorColorCycle = {
            viewModel.setCursorColor(if (uiState.cursorColor == CursorColor.DEFAULT) CursorColor.HIGH_CONTRAST else CursorColor.DEFAULT)
        },
        onAccelerationToggle = { viewModel.setAccelerationOn(!uiState.accelerationOn) },
        onOverlayTimeoutCycle = {
            viewModel.setOverlayTimeout(when (uiState.overlayTimeoutSec) { 0 -> 5; 5 -> 10; 10 -> 15; else -> 0 })
        },
        onDefaultZoomCycle = {
            viewModel.setDefaultZoom(when (uiState.defaultZoom) {
                100 -> 125; 125 -> 150; 150 -> 200; 200 -> 50; 50 -> 75; else -> 100
            })
        },
        onThirdPartyCookiesToggle = { viewModel.setThirdPartyCookies(!uiState.thirdPartyCookies) },
        onClearOnExitToggle = { viewModel.setClearOnExit(!uiState.clearOnExit) },
        onReduceMotionToggle = { viewModel.setReduceMotion(!uiState.reduceMotion) },
        onHighContrastToggle = { viewModel.setHighContrast(!uiState.highContrast) },
        onClearSiteData = viewModel::showClearSiteDialog,
        onClearCache = viewModel::showClearCacheDialog,
        onClearAllData = viewModel::showClearAllDialog,
        onDismissClearDialog = viewModel::dismissClearDialog,
        onConfirmClearSite = viewModel::confirmClearSite,
        onConfirmClearCache = viewModel::confirmClearCache,
        onConfirmClearAll = viewModel::confirmClearAll,
        onOpenAbout = viewModel::openAboutDialog,
        onDismissAbout = viewModel::dismissAboutDialog,
        onOpenKnownLimits = viewModel::openKnownLimits,
        onDismissKnownLimits = viewModel::dismissKnownLimits,
        onNavigateBack = onNavigateBack
    )

    SettingsScreenContent(uiState = uiState, actions = actions, modifier = modifier)
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    actions: SettingsActions,
    modifier: Modifier = Modifier
) {
    if (uiState.activeClearDialog != null) {
        val onConfirm = when (uiState.activeClearDialog) {
            ClearDialogType.CLEAR_SITE -> actions.onConfirmClearSite
            ClearDialogType.CLEAR_CACHE -> actions.onConfirmClearCache
            ClearDialogType.CLEAR_ALL -> actions.onConfirmClearAll
        }
        SettingsClearDialog(
            dialogType = uiState.activeClearDialog,
            currentOrigin = uiState.currentOrigin,
            onConfirm = onConfirm,
            onDismiss = actions.onDismissClearDialog
        )
    }

    if (uiState.isAboutDialogOpen) {
        AboutDialog(
            versionName = uiState.versionName,
            onViewKnownLimits = actions.onOpenKnownLimits,
            onDismiss = actions.onDismissAbout
        )
    }

    if (uiState.isKnownLimitsOpen) {
        KnownLimitsDialog(onDismiss = actions.onDismissKnownLimits)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ThemeTokens.Background)
            .padding(horizontal = ThemeTokens.OverscanHorizontalDp, vertical = ThemeTokens.OverscanVerticalDp)
            .padding(top = 16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "Settings", fontSize = ThemeTokens.TitleSize, fontWeight = FontWeight.Bold, color = ThemeTokens.TextPrimary)
            Text(text = "Press BACK to return", fontSize = ThemeTokens.CaptionSize, color = ThemeTokens.TextSecondary)
        }

        Spacer(modifier = Modifier.height(20.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
            item {
                SettingRow(
                    title = "Search Engine",
                    value = uiState.searchEngine.displayName,
                    description = "Default engine for address bar searches",
                    onClick = actions.onSearchEngineCycle,
                    reduceMotion = uiState.reduceMotion
                )
            }
            item {
                CursorLivePreview(
                    cursorSize = uiState.cursorSize,
                    cursorColor = uiState.cursorColor,
                    cursorSpeed = uiState.cursorSpeed,
                    accelerationOn = uiState.accelerationOn
                )
            }
            item {
                SettingRow(
                    title = "Cursor Size",
                    value = uiState.cursorSize.name,
                    description = "Visual size of the virtual pointer",
                    onClick = actions.onCursorSizeCycle,
                    reduceMotion = uiState.reduceMotion
                )
            }
            item {
                SettingRow(
                    title = "Cursor Speed",
                    value = "${uiState.cursorSpeed} of 5",
                    description = "Sensitivity level for D-pad navigation",
                    onClick = actions.onCursorSpeedCycle,
                    reduceMotion = uiState.reduceMotion
                )
            }
            item {
                SettingRow(
                    title = "Cursor Contrast",
                    value = if (uiState.cursorColor == CursorColor.DEFAULT) "Default (White/Black)" else "High Contrast",
                    description = "Pointer visibility against web pages",
                    onClick = actions.onCursorColorCycle,
                    reduceMotion = uiState.reduceMotion
                )
            }
            item {
                SettingRow(
                    title = "Cursor Acceleration",
                    value = if (uiState.accelerationOn) "On" else "Off",
                    description = "Ramps velocity smoothly when holding direction",
                    role = Role.Switch,
                    onClick = actions.onAccelerationToggle,
                    reduceMotion = uiState.reduceMotion
                )
            }
            item {
                SettingRow(
                    title = "Overlay Timeout",
                    value = if (uiState.overlayTimeoutSec == 0) "Never" else "${uiState.overlayTimeoutSec}s",
                    description = "Auto-dismiss time for the browser top toolbar",
                    onClick = actions.onOverlayTimeoutCycle,
                    reduceMotion = uiState.reduceMotion
                )
            }
            item {
                SettingRow(
                    title = "Default Page Zoom",
                    value = "${uiState.defaultZoom}%",
                    description = "Initial scaling for newly opened websites",
                    onClick = actions.onDefaultZoomCycle,
                    reduceMotion = uiState.reduceMotion
                )
            }
            item {
                SettingRow(
                    title = "Third-Party Cookies",
                    value = if (uiState.thirdPartyCookies) "Allowed" else "Blocked",
                    description = "Required for many streaming and sign-in services",
                    role = Role.Switch,
                    onClick = actions.onThirdPartyCookiesToggle,
                    reduceMotion = uiState.reduceMotion
                )
            }
            if (uiState.currentOrigin != null) {
                item {
                    SettingRow(
                        title = "Clear Data for This Site",
                        value = "Cookies & Storage",
                        description = "Delete storage for ${uiState.currentOrigin}",
                        onClick = actions.onClearSiteData,
                        reduceMotion = uiState.reduceMotion
                    )
                }
            }
            item {
                SettingRow(
                    title = "Clear Browser Cache",
                    value = "All Sites",
                    description = "Frees up local storage across all visited websites",
                    onClick = actions.onClearCache,
                    reduceMotion = uiState.reduceMotion
                )
            }
            item {
                SettingRow(
                    title = "Clear All Browsing Data",
                    value = "Reset Storage",
                    description = "Deletes all cookies, cache, storage, and form data",
                    onClick = actions.onClearAllData,
                    reduceMotion = uiState.reduceMotion
                )
            }
            item {
                SettingRow(
                    title = "Clear Data on Exit",
                    value = if (uiState.clearOnExit) "Enabled" else "Disabled",
                    description = "Clears cache, storage, and cookies when closing app",
                    role = Role.Switch,
                    onClick = actions.onClearOnExitToggle,
                    reduceMotion = uiState.reduceMotion
                )
            }
            item {
                SettingRow(
                    title = "Reduce Motion",
                    value = if (uiState.reduceMotion) "On" else "Off",
                    description = "Eliminates scaling and transition animations",
                    role = Role.Switch,
                    onClick = actions.onReduceMotionToggle,
                    reduceMotion = uiState.reduceMotion
                )
            }
            item {
                SettingRow(
                    title = "High Contrast Theme",
                    value = if (uiState.highContrast) "On" else "Off",
                    description = "Pure black background with high contrast focus rings",
                    role = Role.Switch,
                    onClick = actions.onHighContrastToggle,
                    reduceMotion = uiState.reduceMotion
                )
            }
            item {
                SettingRow(
                    title = "About TVBrowse",
                    value = "v${uiState.versionName}",
                    description = "Version, update notes, and known limits",
                    onClick = actions.onOpenAbout,
                    reduceMotion = uiState.reduceMotion
                )
            }
        }
    }
}
