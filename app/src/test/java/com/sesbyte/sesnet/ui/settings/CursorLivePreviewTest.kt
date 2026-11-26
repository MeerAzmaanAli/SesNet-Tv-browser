package com.sesbyte.sesnet.ui.settings

import com.sesbyte.sesnet.domain.CursorColor
import com.sesbyte.sesnet.domain.CursorSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CursorLivePreviewTest {

    @Test
    fun resolveSizeDp_returnsCorrectDpPerEnum() {
        assertEquals(24f, CursorLivePreviewHelper.resolveSizeDp(CursorSize.SMALL))
        assertEquals(32f, CursorLivePreviewHelper.resolveSizeDp(CursorSize.MEDIUM))
        assertEquals(48f, CursorLivePreviewHelper.resolveSizeDp(CursorSize.LARGE))
    }

    @Test
    fun resolveColors_defaultMode_returnsWhiteFillWithBlackOutline() {
        val colors = CursorLivePreviewHelper.resolveColors(CursorColor.DEFAULT)
        assertEquals(0xFFFFFFFF.toInt(), colors.fillColorInt)
        assertEquals(0xFF000000.toInt(), colors.outlineColorInt)
    }

    @Test
    fun resolveColors_highContrastMode_returnsYellowFillWithBlackOutline() {
        val colors = CursorLivePreviewHelper.resolveColors(CursorColor.HIGH_CONTRAST)
        assertEquals(0xFFFFFF00.toInt(), colors.fillColorInt)
        assertEquals(0xFF000000.toInt(), colors.outlineColorInt)
    }

    @Test
    fun speedDescription_formatsCorrectly() {
        assertEquals("Slow (1/5)", CursorLivePreviewHelper.describeSpeed(1))
        assertEquals("Default (3/5)", CursorLivePreviewHelper.describeSpeed(3))
        assertEquals("Fastest (5/5)", CursorLivePreviewHelper.describeSpeed(5))
    }

    @Test
    fun previewDimensions_areWithinReasonableBounds() {
        val minSize = CursorLivePreviewHelper.resolveSizeDp(CursorSize.SMALL)
        val maxSize = CursorLivePreviewHelper.resolveSizeDp(CursorSize.LARGE)
        assertTrue(minSize >= 20f)
        assertTrue(maxSize <= 64f)
    }
}
