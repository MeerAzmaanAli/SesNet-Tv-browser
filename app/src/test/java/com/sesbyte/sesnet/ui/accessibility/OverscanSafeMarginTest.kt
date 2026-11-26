package com.sesbyte.sesnet.ui.accessibility

import androidx.compose.ui.unit.dp
import com.sesbyte.sesnet.ui.common.ThemeTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit test verifying 5% overscan safe margins on 720p, 1080p, and 4K TV displays (NFR-A9, HFR-38, Section 4.10).
 */
class OverscanSafeMarginTest {

    data class TvDisplayConfig(
        val name: String,
        val widthPx: Int,
        val heightPx: Int,
        val density: Float
    ) {
        val widthDp = widthPx / density
        val heightDp = heightPx / density
        val minHorizontalSafePx = widthPx * 0.05f
        val minVerticalSafePx = heightPx * 0.05f
    }

    private val displays = listOf(
        TvDisplayConfig("720p (HD Ready / tvdpi)", 1280, 720, 1.3333334f),
        TvDisplayConfig("1080p (Full HD / xhdpi)", 1920, 1080, 2.0f),
        TvDisplayConfig("4K (Ultra HD / xxxhdpi)", 3840, 2160, 4.0f)
    )

    @Test
    fun themeTokens_overscanFraction_isFivePercent() {
        assertEquals(0.05f, ThemeTokens.OverscanFraction, 0.001f)
    }

    @Test
    fun themeTokens_overscanHorizontal_matchesTenEightyPDesignSpace() {
        // Standard Android TV design space is 960dp x 540dp
        val expectedHorizontalDp = 960.dp * 0.05f
        assertEquals(expectedHorizontalDp, ThemeTokens.OverscanHorizontalDp)
    }

    @Test
    fun themeTokens_overscanVertical_meetsOrExceedsFivePercent() {
        val minVerticalDp = 540.dp * 0.05f // 27.dp
        assertTrue(
            "Vertical overscan margin (${ThemeTokens.OverscanVerticalDp}) must be >= 5% ($minVerticalDp)",
            ThemeTokens.OverscanVerticalDp >= minVerticalDp
        )
    }

    @Test
    fun overscanMargins_acrossAllResolutions_satisfyFivePercentSafeZone() {
        for (display in displays) {
            val horizontalMarginPx = ThemeTokens.OverscanHorizontalDp.value * display.density
            val verticalMarginPx = ThemeTokens.OverscanVerticalDp.value * display.density

            assertTrue(
                "${display.name}: horizontal margin (${horizontalMarginPx}px) must be >= 5% safe zone (${display.minHorizontalSafePx}px)",
                horizontalMarginPx >= display.minHorizontalSafePx - 0.5f // account for float rounding
            )
            assertTrue(
                "${display.name}: vertical margin (${verticalMarginPx}px) must be >= 5% safe zone (${display.minVerticalSafePx}px)",
                verticalMarginPx >= display.minVerticalSafePx - 0.5f
            )
        }
    }

    @Test
    fun innerSafeArea_maintainsNinetyPercentUsableArea() {
        for (display in displays) {
            val horizontalMarginPx = ThemeTokens.OverscanHorizontalDp.value * display.density
            val verticalMarginPx = ThemeTokens.OverscanVerticalDp.value * display.density

            val safeWidth = display.widthPx - (2 * horizontalMarginPx)
            val safeHeight = display.heightPx - (2 * verticalMarginPx)

            val safeAreaRatio = (safeWidth * safeHeight) / (display.widthPx.toFloat() * display.heightPx)
            // Safe area must be close to 0.90 * 0.90 = 0.81 of total screen area
            assertTrue(
                "${display.name}: inner safe area ratio ($safeAreaRatio) must be <= 0.82",
                safeAreaRatio <= 0.82f
            )
            assertTrue(
                "${display.name}: inner safe area ratio ($safeAreaRatio) must be >= 0.79",
                safeAreaRatio >= 0.79f
            )
        }
    }
}
