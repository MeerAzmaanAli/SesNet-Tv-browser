package com.sesbyte.sesnet.input

/**
 * Pure policy evaluating virtual cursor visibility rules (HFR-15, HFR-20).
 *
 * Implements:
 * - HFR-15: Auto-hide after 5 seconds of inactivity
 * - HFR-15: Hiding during fullscreen video playback
 * - HFR-15: Hiding while the system IME/keyboard is displayed
 * - HFR-20: Hiding when a physical USB or Bluetooth mouse/trackball is connected
 * - Mode rule: Hiding when in FOCUS spatial navigation mode
 */
object CursorVisibilityPolicy {

    const val DEFAULT_IDLE_TIMEOUT_MS: Long = 5000L

    /**
     * Determines whether the virtual pointer cursor should currently be visible.
     */
    fun shouldShowCursor(
        isIdle: Boolean,
        isFullscreenVideo: Boolean,
        isKeyboardVisible: Boolean,
        hasPhysicalMouseAttached: Boolean,
        inputMode: InputMode = InputMode.POINTER
    ): Boolean {
        if (inputMode != InputMode.POINTER) return false
        if (hasPhysicalMouseAttached) return false // HFR-20: Native pointer is used instead
        if (isFullscreenVideo) return false // HFR-15: Hides during video playback
        if (isKeyboardVisible) return false // HFR-15: Hides when keyboard open
        if (isIdle) return false // HFR-15: Auto-hides after idle period
        return true
    }

    /**
     * Evaluates if elapsed time since last cursor movement exceeds the idle timeout.
     */
    fun isIdle(
        lastMovementTimeMs: Long,
        currentTimeMs: Long,
        idleTimeoutMs: Long = DEFAULT_IDLE_TIMEOUT_MS
    ): Boolean {
        if (lastMovementTimeMs <= 0L) return true
        return (currentTimeMs - lastMovementTimeMs) >= idleTimeoutMs
    }
}
