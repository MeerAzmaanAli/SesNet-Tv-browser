package com.sesbyte.sesnet.input

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [CursorVisibilityPolicy] and [PhysicalInputDetector] (HFR-15, HFR-20).
 */
class CursorVisibilityPolicyTest {

    @Test
    fun shouldShowCursor_visibleWhenActiveInPointerModeWithNoMouse() {
        val show = CursorVisibilityPolicy.shouldShowCursor(
            isIdle = false,
            isFullscreenVideo = false,
            isKeyboardVisible = false,
            hasPhysicalMouseAttached = false,
            inputMode = InputMode.POINTER
        )
        assertTrue("Cursor should be visible during active pointer browsing", show)
    }

    @Test
    fun shouldShowCursor_hidesWhenIdle() {
        val show = CursorVisibilityPolicy.shouldShowCursor(
            isIdle = true,
            isFullscreenVideo = false,
            isKeyboardVisible = false,
            hasPhysicalMouseAttached = false,
            inputMode = InputMode.POINTER
        )
        assertFalse("Cursor should auto-hide after idle period", show)
    }

    @Test
    fun shouldShowCursor_hidesDuringFullscreenVideo() {
        val show = CursorVisibilityPolicy.shouldShowCursor(
            isIdle = false,
            isFullscreenVideo = true,
            isKeyboardVisible = false,
            hasPhysicalMouseAttached = false,
            inputMode = InputMode.POINTER
        )
        assertFalse("Cursor should hide during fullscreen video playback", show)
    }

    @Test
    fun shouldShowCursor_hidesWhenKeyboardOpen() {
        val show = CursorVisibilityPolicy.shouldShowCursor(
            isIdle = false,
            isFullscreenVideo = false,
            isKeyboardVisible = true,
            hasPhysicalMouseAttached = false,
            inputMode = InputMode.POINTER
        )
        assertFalse("Cursor should hide when system keyboard is open", show)
    }

    @Test
    fun shouldShowCursor_hidesWhenPhysicalMouseAttached() {
        val show = CursorVisibilityPolicy.shouldShowCursor(
            isIdle = false,
            isFullscreenVideo = false,
            isKeyboardVisible = false,
            hasPhysicalMouseAttached = true,
            inputMode = InputMode.POINTER
        )
        assertFalse("Virtual cursor should hide when physical mouse is connected", show)
    }

    @Test
    fun shouldShowCursor_hidesInFocusMode() {
        val show = CursorVisibilityPolicy.shouldShowCursor(
            isIdle = false,
            isFullscreenVideo = false,
            isKeyboardVisible = false,
            hasPhysicalMouseAttached = false,
            inputMode = InputMode.FOCUS
        )
        assertFalse("Cursor should hide in FOCUS navigation mode", show)
    }

    @Test
    fun isIdle_evaluatesTimeoutCorrectly() {
        val timeout = 5000L
        assertFalse(CursorVisibilityPolicy.isIdle(lastMovementTimeMs = 1000L, currentTimeMs = 4000L, idleTimeoutMs = timeout))
        assertTrue(CursorVisibilityPolicy.isIdle(lastMovementTimeMs = 1000L, currentTimeMs = 6000L, idleTimeoutMs = timeout))
        assertTrue(CursorVisibilityPolicy.isIdle(lastMovementTimeMs = 0L, currentTimeMs = 6000L, idleTimeoutMs = timeout))
    }

    @Test
    fun physicalInputDetector_reportsFalseWhenNoDevices() {
        val detector = PhysicalInputDetector(
            deviceIdsProvider = { intArrayOf() },
            deviceProvider = { null }
        )
        assertFalse(detector.hasPhysicalMouse())
    }
}
