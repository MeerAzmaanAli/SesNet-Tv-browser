package com.sesbyte.sesnet.ui.common

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Design tokens for TVBrowse theme (Section 4.10, NFR-A3, NFR-A9, HFR-38).
 *
 * Enforces:
 * - Text contrast >= 4.5:1
 * - Non-text and focus indicator contrast >= 3:1
 * - Focus outline >= 3 dp with 1.06x scale
 * - Body text >= 18 sp, primary text >= 24 sp
 * - 5% overscan margins on TV displays
 */
object ThemeTokens {

    // Palette (Dark Theme Default)
    val Background = Color(0xFF121212)
    val Surface = Color(0xFF1E1E1E)
    val SurfaceVariant = Color(0xFF242424)
    val TextPrimary = Color(0xFFF0F0F0)
    val TextSecondary = Color(0xFFA0A0A0)
    val FocusRing = Color(0xFF00E5FF)
    val Error = Color(0xFFCF6679)

    // Focus properties (Section 4.10, NFR-A3)
    val FocusRingBorderWidth: Dp = 3.dp
    const val FocusScale: Float = 1.06f

    // High Contrast Palette (NFR-A3)
    val HighContrastBackground = Color(0xFF000000)
    val HighContrastSurface = Color(0xFF1A1A1A)
    val HighContrastTextPrimary = Color(0xFFFFFFFF)
    val HighContrastTextSecondary = Color(0xFFE0E0E0)
    val HighContrastFocusRing = Color(0xFFFFFF00)

    // Typography Scale (Section 4.10, NFR-A3)
    val TitleSize: TextUnit = 32.sp
    val HeadlineSize: TextUnit = 24.sp
    val BodySize: TextUnit = 18.sp
    val CaptionSize: TextUnit = 14.sp

    // Overscan Safe Margins (5% of 1080p, HFR-38, NFR-A9)
    val OverscanHorizontalDp: Dp = 48.dp
    val OverscanVerticalDp: Dp = 28.dp
    const val OverscanFraction: Float = 0.05f
}
