package com.sesbyte.sesnet.ui.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.sesbyte.sesnet.ui.common.ThemeTokens
import kotlinx.coroutines.delay

/**
 * Calm, non-flashing indicator badge announced to TalkBack on input mode change (HFR-44).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ModeChangeBadge(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false
) {
    LaunchedEffect(message) {
        if (message != null) {
            delay(2500L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = message != null,
        enter = if (reduceMotion) fadeIn(animationSpec = androidx.compose.animation.core.snap()) else fadeIn(),
        exit = if (reduceMotion) fadeOut(animationSpec = androidx.compose.animation.core.snap()) else fadeOut(),
        modifier = modifier
    ) {
        if (message != null) {
            val shape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .clip(shape)
                    .background(ThemeTokens.SurfaceVariant)
                    .border(1.dp, ThemeTokens.FocusRing, shape)
                    .padding(horizontal = 24.dp, vertical = 10.dp)
                    .semantics {
                        this.liveRegion = LiveRegionMode.Polite
                        this.contentDescription = message
                    }
            ) {
                Text(
                    text = message,
                    fontSize = ThemeTokens.BodySize,
                    fontWeight = FontWeight.Medium,
                    color = ThemeTokens.TextPrimary
                )
            }
        }
    }
}
