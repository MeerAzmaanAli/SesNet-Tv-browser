package com.sesbyte.sesnet.ui.settings

import androidx.compose.runtime.Composable
import com.sesbyte.sesnet.ui.common.ConfirmDialog

/**
 * Accessible confirmation dialog for data clearing controls (FR-16, NFR-A7).
 */
@Composable
fun SettingsClearDialog(
    dialogType: ClearDialogType,
    currentOrigin: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    when (dialogType) {
        ClearDialogType.CLEAR_SITE -> {
            val originLabel = currentOrigin ?: "this website"
            ConfirmDialog(
                title = "Clear Site Data",
                message = "Delete cookies and storage for $originLabel?\n\n(Note: Android WebView shares HTTP cache across all sites. Use 'Clear Cache' below to clear cached files).",
                confirmLabel = "Clear Site",
                onConfirm = onConfirm,
                onDismiss = onDismiss
            )
        }
        ClearDialogType.CLEAR_CACHE -> {
            ConfirmDialog(
                title = "Clear Browser Cache",
                message = "Clear cached web pages, images, and network responses for all websites? This frees up local TV disk storage.",
                confirmLabel = "Clear Cache",
                onConfirm = onConfirm,
                onDismiss = onDismiss
            )
        }
        ClearDialogType.CLEAR_ALL -> {
            ConfirmDialog(
                title = "Clear All Browsing Data",
                message = "Delete all cookies, site storage, cache, and form data across all websites? You will be signed out of all websites.",
                confirmLabel = "Clear All Data",
                onConfirm = onConfirm,
                onDismiss = onDismiss
            )
        }
    }
}
