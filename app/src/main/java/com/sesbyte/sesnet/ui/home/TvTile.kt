package com.sesbyte.sesnet.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.sesbyte.sesnet.domain.QuickAccessItem
import com.sesbyte.sesnet.ui.common.ThemeTokens
import com.sesbyte.sesnet.ui.common.tvFocus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Quick access grid tile component with TalkBack custom accessibility actions (FR-01, FR-03, FR-06, NFR-A2, NFR-A3).
 */
@OptIn(ExperimentalTvMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun TvTile(
    tile: QuickAccessItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    onMove: (() -> Unit)? = null,
    isMoving: Boolean = false
) {
    val shape = RoundedCornerShape(12.dp)
    val tileColor = resolveTileColor(tile.origin)
    val displayLetter = tile.title.trim().firstOrNull()?.uppercase() ?: "?"
    val interactionSource = remember { MutableInteractionSource() }

    val actions = buildList {
        if (onEdit != null) {
            add(CustomAccessibilityAction("Edit tile") { onEdit(); true })
        }
        if (onDelete != null) {
            add(CustomAccessibilityAction("Delete tile") { onDelete(); true })
        }
        if (onMove != null) {
            add(CustomAccessibilityAction("Move tile") { onMove(); true })
        }
    }

    val desc = if (isMoving) "${tile.title} tile, moving" else "${tile.title} tile"
    val coroutineScope = rememberCoroutineScope()
    var longPressJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var longPressConsumed by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .semantics {
                this.role = Role.Button
                this.contentDescription = desc
                if (actions.isNotEmpty()) {
                    this.customActions = actions
                }
            }
            .then(
                if (isMoving) {
                    Modifier.border(3.dp, ThemeTokens.FocusRing, shape)
                } else {
                    Modifier
                }
            )
            .tvFocus(interactionSource = interactionSource, shape = shape)
            .clip(shape)
            .background(if (isMoving) ThemeTokens.SurfaceVariant else ThemeTokens.Surface)
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.key == Key.DirectionCenter || keyEvent.key == Key.Enter) {
                    if (keyEvent.type == KeyEventType.KeyDown) {
                        if (longPressJob == null && onLongClick != null) {
                            longPressConsumed = false
                            longPressJob = coroutineScope.launch {
                                delay(500L)
                                longPressConsumed = true
                                onLongClick.invoke()
                            }
                        }
                        true
                    } else if (keyEvent.type == KeyEventType.KeyUp) {
                        longPressJob?.cancel()
                        longPressJob = null
                        if (longPressConsumed) {
                            longPressConsumed = false
                            true
                        } else {
                            onClick()
                            true
                        }
                    } else false
                } else false
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(16.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(tileColor)
        ) {
            Text(
                text = displayLetter,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = if (isMoving) "${tile.title} (Moving)" else tile.title,
            fontSize = ThemeTokens.BodySize,
            fontWeight = FontWeight.Medium,
            color = if (isMoving) ThemeTokens.FocusRing else ThemeTokens.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

private val BRAND_COLORS = mapOf(
    "youtube.com" to Color(0xFFFF0000),
    "netflix.com" to Color(0xFFE50914),
    "google.com" to Color(0xFF4285F4),
    "wikipedia.org" to Color(0xFF555555),
    "reddit.com" to Color(0xFFFF4500)
)

private val FALLBACK_PALETTE = listOf(
    Color(0xFFE53935),
    Color(0xFF8E24AA),
    Color(0xFF1E88E5),
    Color(0xFF00ACC1),
    Color(0xFF43A047),
    Color(0xFFFB8C00),
    Color(0xFFF4511E)
)

private fun resolveTileColor(origin: String): Color {
    val lower = origin.lowercase()
    for ((brand, color) in BRAND_COLORS) {
        if (lower.contains(brand)) return color
    }
    val hash = abs(origin.trim().lowercase().hashCode())
    return FALLBACK_PALETTE[hash % FALLBACK_PALETTE.size]
}
