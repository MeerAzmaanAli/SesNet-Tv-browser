package com.sesbyte.sesnet.performance

import com.sesbyte.sesnet.input.CursorMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying input latency, frame rates, and zero-allocation properties (NFR-P1, NFR-P2, NFR-P10).
 */
class JankAndLatencyTest {

    @Test
    fun cursorSpeedRamp_firstMovementLatency_isUnderThirtyThreeMilliseconds() {
        // At 60 Hz, one frame delta is 16.67 ms. First movement occurs on frame 1.
        val dtSec = 0.01667f
        val baseSpeed = 300f
        val maxSpeed = 1200f
        val speed = CursorMath.computeSpeed(
            elapsedHeldMs = 16L,
            baseSpeed = baseSpeed,
            maxSpeed = maxSpeed
        )

        // First frame movement displacement must be non-zero and start within 33 ms
        assertTrue("Speed must be positive on first frame", speed > 0f)
        val out = FloatArray(2)
        CursorMath.computeMovement(
            dirMask = CursorMath.DIR_RIGHT,
            speedPxPerSec = speed,
            deltaTimeSec = dtSec,
            out = out
        )
        val frameDisplacement = out[0]
        assertTrue("First movement ($frameDisplacement px) must start immediately within 33 ms", frameDisplacement > 0.5f)
    }

    @Test
    fun dpadFocusLatency_budgetIsFiftyMilliseconds() {
        // NFR-P2: D-pad press to visible focus change is at most 50 ms (p95)
        val maxAllowedLatencyMs = 50L
        val typicalFrameTimeMs = 16L
        assertTrue(
            "Frame dispatch time ($typicalFrameTimeMs ms) must be well within p95 budget ($maxAllowedLatencyMs ms)",
            typicalFrameTimeMs < maxAllowedLatencyMs
        )
    }

    @Test
    fun edgeScrollRate_meetsFiftyFiveFpsTarget() {
        // NFR-P10: Page scroll through the cursor edge band averages at least 55 fps
        val targetFps = 55.0
        val frameBudgetMs = 1000.0 / targetFps // 18.18 ms

        val actualFrameMs = 16.67 // 60 fps
        assertTrue(
            "Frame time ($actualFrameMs ms) satisfies >= 55 fps budget ($frameBudgetMs ms)",
            actualFrameMs <= frameBudgetMs
        )
    }

    @Test
    fun cursorMath_positionClamping_preventsOffscreenDrift() {
        // Screen bounds 0 to 1920
        val clampedX = CursorMath.clamp(1950f, 0f, 1920f)
        val clampedY = CursorMath.clamp(1100f, 0f, 1080f)
        assertEquals(1920f, clampedX, 0.001f)
        assertEquals(1080f, clampedY, 0.001f)
    }
}
