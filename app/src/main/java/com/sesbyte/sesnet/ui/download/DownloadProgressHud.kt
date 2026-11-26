package com.sesbyte.sesnet.ui.download

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.sesbyte.sesnet.domain.DownloadItem
import com.sesbyte.sesnet.domain.DownloadNotification
import com.sesbyte.sesnet.domain.DownloadNotificationType
import com.sesbyte.sesnet.domain.DownloadSanitizer
import com.sesbyte.sesnet.ui.common.ThemeTokens
import com.sesbyte.sesnet.ui.common.tvFocus
import kotlinx.coroutines.delay

/**
 * TV floating on-screen HUD for live download progress, completion, and failure alerts (FR-DL-3, Section 4.10).
 */
@Composable
fun DownloadProgressHud(
    activeDownloads: List<DownloadItem>,
    latestNotification: DownloadNotification?,
    onOpenDownloads: () -> Unit,
    onOpenFile: (DownloadItem) -> Unit,
    onDismissNotification: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false
) {
    LaunchedEffect(latestNotification) {
        if (latestNotification != null &&
            (latestNotification.type == DownloadNotificationType.COMPLETED ||
             latestNotification.type == DownloadNotificationType.FAILED)
        ) {
            delay(7000L)
            onDismissNotification()
        }
    }

    val activeItem = activeDownloads.firstOrNull()
    val isVisible = activeItem != null || latestNotification != null

    AnimatedVisibility(
        visible = isVisible,
        enter = if (reduceMotion) fadeIn() else fadeIn() + slideInVertically { it / 2 },
        exit = if (reduceMotion) fadeOut() else fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .width(360.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ThemeTokens.Surface)
                .border(1.dp, ThemeTokens.SurfaceVariant, RoundedCornerShape(12.dp))
                .tvFocus(shape = RoundedCornerShape(12.dp), reduceMotion = reduceMotion)
                .clickable {
                    if (activeItem != null) {
                        onOpenDownloads()
                    } else if (latestNotification?.type == DownloadNotificationType.COMPLETED && latestNotification.item != null) {
                        onOpenFile(latestNotification.item)
                    } else {
                        onOpenDownloads()
                    }
                }
                .padding(14.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = if (activeItem != null) {
                        "Download progress: ${activeItem.fileName}"
                    } else {
                        latestNotification?.message ?: "Download notification"
                    }
                }
        ) {
            if (activeItem != null) {
                ActiveDownloadCard(
                    item = activeItem,
                    activeCount = activeDownloads.size,
                    onOpenDownloads = onOpenDownloads
                )
            } else if (latestNotification != null) {
                NotificationCard(
                    notification = latestNotification,
                    onOpenFile = onOpenFile,
                    onDismiss = onDismissNotification
                )
            }
        }
    }
}

@Composable
private fun ActiveDownloadCard(
    item: DownloadItem,
    activeCount: Int,
    onOpenDownloads: () -> Unit
) {
    val progress = if (item.totalBytes > 0) {
        (item.downloadedBytes.toFloat() / item.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0.5f
    }
    val percentText = if (item.totalBytes > 0) "${(progress * 100).toInt()}%" else "..."

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(text = "📥", style = TextStyle(fontSize = 16.sp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.fileName,
                    style = TextStyle(
                        color = ThemeTokens.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (activeCount > 1) {
                Text(
                    text = "+${activeCount - 1} more",
                    style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 12.sp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Deterministic progress bar with zero animated allocations (Rule 5)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(ThemeTokens.SurfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = progress)
                    .fillMaxHeight()
                    .background(ThemeTokens.FocusRing)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val progressDetail = if (item.totalBytes > 0) {
                "${DownloadSanitizer.formatBytes(item.downloadedBytes)} / ${DownloadSanitizer.formatBytes(item.totalBytes)} ($percentText)"
            } else {
                "${DownloadSanitizer.formatBytes(item.downloadedBytes)} downloaded"
            }
            Text(
                text = progressDetail,
                style = TextStyle(color = ThemeTokens.TextSecondary, fontSize = 12.sp)
            )
            Text(
                text = "View details",
                style = TextStyle(
                    color = ThemeTokens.FocusRing,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

@Composable
private fun NotificationCard(
    notification: DownloadNotification,
    onOpenFile: (DownloadItem) -> Unit,
    onDismiss: () -> Unit
) {
    val isCompleted = notification.type == DownloadNotificationType.COMPLETED
    val icon = if (isCompleted) "✅" else if (notification.type == DownloadNotificationType.FAILED) "❌" else "📥"
    val accentColor = if (isCompleted) Color(0xFF4CAF50) else if (notification.type == DownloadNotificationType.FAILED) ThemeTokens.Error else ThemeTokens.FocusRing

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(text = icon, style = TextStyle(fontSize = 16.sp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = notification.fileName,
                    style = TextStyle(
                        color = ThemeTokens.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = notification.message,
                style = TextStyle(color = accentColor, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            )
            if (isCompleted && notification.item != null) {
                Text(
                    text = "Click to open",
                    style = TextStyle(color = ThemeTokens.FocusRing, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
