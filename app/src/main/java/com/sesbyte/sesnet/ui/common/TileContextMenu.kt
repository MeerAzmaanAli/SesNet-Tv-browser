package com.sesbyte.sesnet.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.sesbyte.sesnet.domain.QuickAccessItem
import kotlinx.coroutines.delay

/**
 * Context menu for Quick Access tiles (FR-06: Edit, Delete, Move).
 * Protects against accidental immediate click transfer from initiating long-press.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TileContextMenu(
    tile: QuickAccessItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMove: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val dialogShape = RoundedCornerShape(16.dp)
        val itemShape = RoundedCornerShape(8.dp)

        var isInteractionReady by remember { mutableStateOf(false) }
        var hasReceivedKeyDown by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            delay(400L)
            isInteractionReady = true
        }

        Box(
            modifier = modifier
                .width(420.dp)
                .clip(dialogShape)
                .background(ThemeTokens.Surface)
                .border(1.dp, ThemeTokens.SurfaceVariant, dialogShape)
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.key == Key.DirectionCenter || keyEvent.key == Key.Enter) {
                        if (keyEvent.type == KeyEventType.KeyDown) {
                            hasReceivedKeyDown = true
                            false
                        } else if (keyEvent.type == KeyEventType.KeyUp) {
                            if (!hasReceivedKeyDown || !isInteractionReady) {
                                true
                            } else {
                                false
                            }
                        } else false
                    } else false
                }
                .padding(24.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = tile.title,
                    fontSize = ThemeTokens.HeadlineSize,
                    fontWeight = FontWeight.Bold,
                    color = ThemeTokens.TextPrimary
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Edit Option
                ContextMenuItem(
                    label = "Edit website",
                    onClick = { if (isInteractionReady) onEdit() },
                    shape = itemShape
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Move Option
                ContextMenuItem(
                    label = "Move tile",
                    onClick = { if (isInteractionReady) onMove() },
                    shape = itemShape
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Delete Option
                ContextMenuItem(
                    label = "Delete tile",
                    onClick = { if (isInteractionReady) onDelete() },
                    shape = itemShape,
                    isDestructive = true
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Cancel Option
                ContextMenuItem(
                    label = "Cancel",
                    onClick = onDismiss,
                    shape = itemShape
                )
            }
        }
    }
}

@Composable
private fun ContextMenuItem(
    label: String,
    onClick: () -> Unit,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    isDestructive: Boolean = false
) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                this.role = Role.Button
                this.contentDescription = label
            }
            .tvFocus(
                focusedBorderColor = if (isDestructive) ThemeTokens.Error else ThemeTokens.FocusRing,
                shape = shape
            )
            .clip(shape)
            .background(ThemeTokens.SurfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = label,
            fontSize = ThemeTokens.BodySize,
            color = if (isDestructive) ThemeTokens.Error else ThemeTokens.TextPrimary
        )
    }
}
