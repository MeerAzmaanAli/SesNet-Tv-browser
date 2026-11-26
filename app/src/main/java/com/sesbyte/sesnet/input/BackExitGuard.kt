package com.sesbyte.sesnet.input

/**
 * Enforces the double-press back button exit guard on the TV Home screen (FR-21, HFR-11).
 *
 * Exits only if Back is pressed twice within [doublePressThresholdMs] (default 2000 ms).
 */
class BackExitGuard(
    private val doublePressThresholdMs: Long = 2000L
) {

    private var lastPressTimeMs: Long = 0L

    enum class Result {
        WARN_EXIT,
        CONFIRMED_EXIT
    }

    /**
     * Evaluates a Back press on the Home screen.
     *
     * @param currentTimeMs Monotonic clock timestamp (e.g. SystemClock.uptimeMillis()).
     * @return [Result.CONFIRMED_EXIT] if pressed within threshold, [Result.WARN_EXIT] otherwise.
     */
    fun onBackPress(currentTimeMs: Long): Result {
        val elapsed = currentTimeMs - lastPressTimeMs
        return if (lastPressTimeMs > 0L && elapsed in 1..doublePressThresholdMs) {
            lastPressTimeMs = 0L
            Result.CONFIRMED_EXIT
        } else {
            lastPressTimeMs = currentTimeMs
            Result.WARN_EXIT
        }
    }

    /**
     * Resets the guard state.
     */
    fun reset() {
        lastPressTimeMs = 0L
    }
}
