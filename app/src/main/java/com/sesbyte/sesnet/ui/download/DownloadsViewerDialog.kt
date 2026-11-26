package com.sesbyte.sesnet.ui.download

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.sesbyte.sesnet.domain.DownloadItem
import com.sesbyte.sesnet.domain.DownloadSanitizer
import com.sesbyte.sesnet.domain.DownloadStatus
import com.sesbyte.sesnet.platform.FileOpener
import com.sesbyte.sesnet.ui.common.ThemeTokens
import com.sesbyte.sesnet.ui.common.tvFocus
import java.io.File

/**
 * TV modal dialog displaying the list of downloaded and active files (FR-DL-4).
 */
@Composable
fun DownloadsViewerDialog(
    downloads: List<DownloadItem>,
    onOpenFile: (DownloadItem) -> Unit,
    onDeleteFile: (DownloadItem) -> Unit,
    onCancelDownload: (DownloadItem) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false
) {
    val initialFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        initialFocusRequester.requestFocus()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.85f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(680.dp)
                .height(480.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(ThemeTokens.Surface)
                .padding(24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Downloads (${downloads.size})",
                    style = TextStyle(
                        color = ThemeTokens.TextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                DownloadDialogActionButton(
                    label = "Close",
                    text = "Close",
                    onClick = onDismiss,
                    reduceMotion = reduceMotion,
                    modifier = Modifier.focusRequester(initialFocusRequester)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (downloads.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No downloaded files yet.",
                        style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 16.sp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(downloads, key = { it.id }) { item ->
                        DownloadItemRow(
                            item = item,
                            onOpen = { onOpenFile(item) },
                            onDelete = { onDeleteFile(item) },
                            onCancel = { onCancelDownload(item) },
                            reduceMotion = reduceMotion
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadItemRow(
    item: DownloadItem,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onCancel: () -> Unit,
    reduceMotion: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ThemeTokens.SurfaceVariant)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.fileName,
                style = TextStyle(
                    color = ThemeTokens.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            val detail = when (item.status) {
                DownloadStatus.DOWNLOADING -> "Downloading: ${DownloadSanitizer.formatBytes(item.downloadedBytes)} / ${DownloadSanitizer.formatBytes(item.totalBytes)}"
                DownloadStatus.COMPLETED -> "Completed • ${DownloadSanitizer.formatBytes(item.downloadedBytes)}"
                DownloadStatus.FAILED -> "Download failed"
                DownloadStatus.CANCELLED -> "Cancelled"
                DownloadStatus.PENDING -> "Pending..."
            }
            Text(
                text = detail,
                style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 13.sp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (item.status == DownloadStatus.COMPLETED) {
                val context = LocalContext.current
                DownloadDialogActionButton(
                    label = "Open ${item.fileName}",
                    text = "Open",
                    onClick = {
                        val f = File(item.filePath)
                        FileOpener.openFile(context, f, item.mimeType, item.fileName)
                    },
                    reduceMotion = reduceMotion
                )
                DownloadDialogActionButton(
                    label = "View ${item.fileName}",
                    text = "View",
                    onClick = onOpen,
                    reduceMotion = reduceMotion
                )
                DownloadDialogActionButton(
                    label = "Delete ${item.fileName}",
                    text = "Delete",
                    onClick = onDelete,
                    reduceMotion = reduceMotion
                )
            } else if (item.status == DownloadStatus.DOWNLOADING) {
                DownloadDialogActionButton(
                    label = "Cancel download",
                    text = "Cancel",
                    onClick = onCancel,
                    reduceMotion = reduceMotion
                )
            } else {
                DownloadDialogActionButton(
                    label = "Delete item",
                    text = "Delete",
                    onClick = onDelete,
                    reduceMotion = reduceMotion
                )
            }
        }
    }
}

@Composable
private fun DownloadDialogActionButton(
    label: String,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(ThemeTokens.Surface)
            .semantics {
                this.contentDescription = label
                this.role = Role.Button
            }
            .tvFocus(shape = RoundedCornerShape(6.dp), reduceMotion = reduceMotion)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = ThemeTokens.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        )
    }
}
