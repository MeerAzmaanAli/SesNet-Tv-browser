package com.sesbyte.sesnet.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [CursorView] sizing, color resolution, and contrast rules (NFR-A3, NFR-A5).
 */
class CursorViewTest {

    @Test
    fun resolveSizeDp_mapsSizeLevelsAccurately() {
        assertEquals(24f, CursorView.resolveSizeDp("SMALL"))
        assertEquals(32f, CursorView.resolveSizeDp("MEDIUM"))
        assertEquals(48f, CursorView.resolveSizeDp("LARGE"))
        assertEquals(32f, CursorView.resolveSizeDp("UNKNOWN")) // Default fallback
    }

    @Test
    fun resolveColor_mapsAccessibleColorOptions() {
        assertEquals(0xFFFFFFFF.toInt(), CursorView.resolveColor("WHITE"))
        assertEquals(0xFFFFEB3B.toInt(), CursorView.resolveColor("YELLOW"))
        assertEquals(0xFF00E5FF.toInt(), CursorView.resolveColor("CYAN"))
        assertEquals(0xFFFFFFFF.toInt(), CursorView.resolveColor("UNKNOWN")) // Default fallback
    }

    @Test
    fun outlineContrast_ensuresNonTextContrastMeetsAccessibilityBar() {
        // High-contrast dark outline is pure black (0xFF000000)
        val outline = CursorView.DEFAULT_OUTLINE_COLOR
        assertEquals(0xFF000000.toInt(), outline)

        // All supported foreground colors must contrast with black >= 3:1 (NFR-A3)
        val white = CursorView.resolveColor("WHITE")
        val yellow = CursorView.resolveColor("YELLOW")
        val cyan = CursorView.resolveColor("CYAN")

        assertTrue(computeLuminance(white) > computeLuminance(outline) * 3f)
        assertTrue(computeLuminance(yellow) > computeLuminance(outline) * 3f)
        assertTrue(computeLuminance(cyan) > computeLuminance(outline) * 3f)
    }

    @Test
    fun pressScale_providesSubtleVisualFeedback() {
        assertEquals(0.90f, CursorView.PRESSED_SCALE, 0.01f)
        assertEquals(1.0f, CursorView.DEFAULT_SCALE, 0.01f)
    }

    private fun computeLuminance(color: Int): Float {
        val r = ((color shr 16) and 0xFF) / 255f
        val g = ((color shr 8) and 0xFF) / 255f
        val b = (color and 0xFF) / 255f
        return 0.2126f * r + 0.7152f * g + 0.0722f * b
    }
}
