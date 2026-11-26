package com.sesbyte.sesnet.performance

/**
 * Monitors frame pacing and jank rates across the UI (NFR-P1, Section 4.9).
 *
 * Tracks:
 * - Total frames
 * - Janky frames (> 16.7 ms at 60 Hz)
 * - Frozen frames (> 700 ms)
 * - Zero allocations in per-frame sampling path
 */
class JankMonitor(
    private val frameBudgetNs: Long = 16_666_667L,
    private val frozenBudgetNs: Long = 700_000_000L
) {
    var totalFrames: Long = 0L
        private set
    var jankFrames: Long = 0L
        private set
    var frozenFrames: Long = 0L
        private set

    fun onFrame(frameDurationNs: Long) {
        totalFrames++
        if (frameDurationNs > frozenBudgetNs) {
            frozenFrames++
            jankFrames++
        } else if (frameDurationNs > frameBudgetNs) {
            jankFrames++
        }
    }

    val jankPercentage: Float
        get() = if (totalFrames > 0) (jankFrames.toFloat() / totalFrames) * 100f else 0f

    fun isWithinBudget(): Boolean = jankPercentage <= 1.0f && frozenFrames == 0L

    fun reset() {
        totalFrames = 0L
        jankFrames = 0L
        frozenFrames = 0L
    }
}
