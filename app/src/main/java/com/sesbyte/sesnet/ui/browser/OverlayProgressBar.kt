package com.sesbyte.sesnet.ui.browser

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sesbyte.sesnet.ui.common.ThemeTokens

/**
 * 3 dp linear progress bar indicating page load progress (FR-09, Section 4.5).
 * Uses high-contrast focus ring token and supports reduce motion.
 */
@Composable
fun OverlayProgressBar(
    progress: Int,
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    reduceMotion: Boolean = false
) {
    if (!isLoading && progress >= 100) return

    val progressFraction = (progress.coerceIn(0, 100) / 100f)
    val animatedFraction by animateFloatAsState(
        targetValue = progressFraction,
        label = "overlayProgress"
    )
    val effectiveFraction = if (reduceMotion) progressFraction else animatedFraction

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(3.dp)
            .background(ThemeTokens.SurfaceVariant)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction = effectiveFraction)
                .height(3.dp)
                .background(ThemeTokens.FocusRing)
        )
    }
}
