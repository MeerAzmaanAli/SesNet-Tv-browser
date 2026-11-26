package com.sesbyte.sesnet.input

/**
 * Pure handler for key debounce and long-press timing (HFR-13, Section 4.5).
 *
 * Implements:
 * - 150 ms debounce window ignoring accidental double-clicks from bouncy remotes
 * - 500 ms long-press detection that transitions state and prevents dual click triggering
 */
class KeyDebounceHandler(
    private val debounceThresholdMs: Long = 150L,
    private val longPressThresholdMs: Long = 500L
) {

    enum class ClickResult {
        IGNORED_DEBOUNCED,
        DOWN_PENDING,
        SHORT_CLICK,
        LONG_PRESS,
        UP_AFTER_LONG_PRESS
    }

    private var lastOkUpTimeMs: Long = -1000L
    private var lastOkDownTimeMs: Long = -1000L
    private var isLongPressed: Boolean = false

    /**
     * Evaluates an incoming OK / Center key down event against debounce timing.
     */
    fun onOkDown(eventTimeMs: Long): ClickResult {
        if (eventTimeMs - lastOkUpTimeMs < debounceThresholdMs ||
            eventTimeMs - lastOkDownTimeMs < debounceThresholdMs
        ) {
            return ClickResult.IGNORED_DEBOUNCED
        }
        lastOkDownTimeMs = eventTimeMs
        isLongPressed = false
        return ClickResult.DOWN_PENDING
    }

    /**
     * Checks if current press duration has crossed the long-press threshold.
     */
    fun checkLongPress(currentTimeMs: Long): ClickResult? {
        if (lastOkDownTimeMs > 0 && !isLongPressed) {
            if (currentTimeMs - lastOkDownTimeMs >= longPressThresholdMs) {
                isLongPressed = true
                return ClickResult.LONG_PRESS
            }
        }
        return null
    }

    /**
     * Evaluates OK / Center key release: returns [ClickResult.SHORT_CLICK] if held < 500 ms,
     * or [ClickResult.UP_AFTER_LONG_PRESS] if long-press was already triggered.
     */
    fun onOkUp(eventTimeMs: Long): ClickResult {
        lastOkUpTimeMs = eventTimeMs
        val wasLongPressed = isLongPressed
        isLongPressed = false

        return if (wasLongPressed) {
            ClickResult.UP_AFTER_LONG_PRESS
        } else {
            val duration = eventTimeMs - lastOkDownTimeMs
            if (duration >= longPressThresholdMs) {
                ClickResult.UP_AFTER_LONG_PRESS
            } else {
                ClickResult.SHORT_CLICK
            }
        }
    }

    /**
     * Resets timing history.
     */
    fun reset() {
        lastOkUpTimeMs = -1000L
        lastOkDownTimeMs = -1000L
        isLongPressed = false
    }
}
