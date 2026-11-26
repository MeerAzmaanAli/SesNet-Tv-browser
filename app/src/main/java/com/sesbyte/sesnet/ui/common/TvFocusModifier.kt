package com.sesbyte.sesnet.ui.common

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * CompositionLocal providing current reduced motion state across the UI hierarchy (NFR-A4).
 */
val LocalReduceMotion = compositionLocalOf { false }

/**
 * Shared tvFocus modifier (Section 4.10, Rule 6, NFR-A3, NFR-A4).
 * Combines 1.06x scale transform with 3 dp outline border.
 * Animates scale inside graphicsLayer to avoid Compose recomposition during animation.
 * When reduceMotion is enabled, scale changes are applied instantly without animation.
 */
@Composable
fun Modifier.tvFocus(
    interactionSource: MutableInteractionSource? = null,
    focusedBorderColor: Color = ThemeTokens.FocusRing,
    focusedBorderWidth: Dp = ThemeTokens.FocusRingBorderWidth,
    focusedScale: Float = ThemeTokens.FocusScale,
    shape: Shape = RoundedCornerShape(12.dp),
    reduceMotion: Boolean = LocalReduceMotion.current
): Modifier {
    val actualSource = interactionSource ?: remember { MutableInteractionSource() }
    val isFocused by actualSource.collectIsFocusedAsState()
    val targetScale = if (isFocused) focusedScale else 1.0f

    val scale by animateFloatAsState(
        targetValue = targetScale,
        label = "tvFocusScale"
    )
    val effectiveScale = if (reduceMotion) targetScale else scale

    return this
        .then(
            if (interactionSource == null) {
                Modifier.focusable(interactionSource = actualSource)
            } else {
                Modifier
            }
        )
        .graphicsLayer {
            scaleX = effectiveScale
            scaleY = effectiveScale
        }
        .then(
            if (isFocused) {
                Modifier.border(focusedBorderWidth, focusedBorderColor, shape)
            } else {
                Modifier
            }
        )
}
