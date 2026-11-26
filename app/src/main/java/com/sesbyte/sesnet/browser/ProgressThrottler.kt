package com.sesbyte.sesnet.browser

import kotlin.math.abs

/**
 * Throttles progress updates to avoid Compose recomposition churn on every progress tick (FR-10, Section 4.5).
 *
 * Enforces:
 * - Immediate emission for start (<= 0) and completion (>= 100).
 * - Intermediate emission only if elapsed time >= [minIntervalMs] OR delta >= [minDeltaPercent].
 */
class ProgressThrottler(
    private val minIntervalMs: Long = 100L,
    private val minDeltaPercent: Int = 5,
    private val clock: () -> Long = System::currentTimeMillis
) {
    private var lastEmittedProgress: Int = 0
    private var lastEmittedTimeMs: Long = clock()

    /**
     * Determines whether [newProgress] should trigger a state update.
     *
     * @param newProgress Loading percentage (0..100).
     * @param currentTimeMs Current timestamp in milliseconds (defaults to [clock]).
     * @return True if progress should be emitted to consumers.
     */
    fun shouldEmit(newProgress: Int, currentTimeMs: Long = clock()): Boolean {
        if (newProgress <= 0 || newProgress >= 100) {
            lastEmittedProgress = newProgress
            lastEmittedTimeMs = currentTimeMs
            return true
        }

        val delta = abs(newProgress - lastEmittedProgress)
        val elapsed = currentTimeMs - lastEmittedTimeMs

        if (delta >= minDeltaPercent || elapsed >= minIntervalMs) {
            lastEmittedProgress = newProgress
            lastEmittedTimeMs = currentTimeMs
            return true
        }

        return false
    }

    /**
     * Resets throttler state when starting a new page load.
     */
    fun reset() {
        lastEmittedProgress = 0
        lastEmittedTimeMs = clock()
    }
}
