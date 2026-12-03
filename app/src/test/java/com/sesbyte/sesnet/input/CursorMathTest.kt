package com.sesbyte.sesnet.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for pure CursorMath logic (Section 4.4, 4.5, Rule 4).
 * Written test-first before CursorMath implementation.
 */
class CursorMathTest {

    @Test
    fun clamp_insideBounds_returnsSameValue() {
        val result = CursorMath.clamp(100f, 0f, 1920f)
        assertEquals(100f, result, 0.001f)
    }

    @Test
    fun clamp_belowMin_returnsMin() {
        val result = CursorMath.clamp(-15f, 0f, 1920f)
        assertEquals(0f, result, 0.001f)
    }

    @Test
    fun clamp_aboveMax_returnsMax() {
        val result = CursorMath.clamp(2000f, 0f, 1920f)
        assertEquals(1920f, result, 0.001f)
    }

    @Test
    fun computeVelocity_atStart_returnsBaseSpeed() {
        val speed = CursorMath.computeSpeed(
            elapsedHeldMs = 0L,
            baseSpeed = 300f,
            maxSpeed = 1500f,
            rampDurationMs = 600L
        )
        assertEquals(300f, speed, 0.01f)
    }

    @Test
    fun computeVelocity_atOrPastRampDuration_returnsMaxSpeed() {
        val speedAtRamp = CursorMath.computeSpeed(
            elapsedHeldMs = 600L,
            baseSpeed = 300f,
            maxSpeed = 1500f,
            rampDurationMs = 600L
        )
        assertEquals(1500f, speedAtRamp, 0.01f)

        val speedPastRamp = CursorMath.computeSpeed(
            elapsedHeldMs = 1200L,
            baseSpeed = 300f,
            maxSpeed = 1500f,
            rampDurationMs = 600L
        )
        assertEquals(1500f, speedPastRamp, 0.01f)
    }

    @Test
    fun computeVelocity_midpoint_followsEaseOutCurve() {
        val midSpeed = CursorMath.computeSpeed(
            elapsedHeldMs = 300L,
            baseSpeed = 0f,
            maxSpeed = 1000f,
            rampDurationMs = 600L
        )
        // With ease-out curve (1 - (1-t)^2), at t=0.5: factor = 1 - 0.25 = 0.75
        // Midpoint speed should be greater than linear (500f), around 750f
        assertTrue("Speed at midpoint ($midSpeed) must exceed linear 500f due to ease-out", midSpeed > 600f)
        assertTrue("Speed at midpoint ($midSpeed) must be <= 850f", midSpeed <= 850f)
    }

    @Test
    fun computeDelta_singleDirection_calculatesCorrectDistance() {
        val delta = CursorMath.computeMovementDelta(
            dirMask = CursorMath.DIR_RIGHT,
            speedPxPerSec = 1000f,
            deltaTimeSec = 0.016f // ~60 fps frame time (16 ms)
        )
        assertEquals(16f, delta.dx, 0.01f)
        assertEquals(0f, delta.dy, 0.01f)
    }

    @Test
    fun computeDelta_diagonalDirection_normalizesVector() {
        val delta = CursorMath.computeMovementDelta(
            dirMask = CursorMath.DIR_DOWN or CursorMath.DIR_RIGHT,
            speedPxPerSec = 1000f,
            deltaTimeSec = 0.016f
        )
        // diagonal factor = 1 / sqrt(2) ≈ 0.7071
        val expected = 16f * 0.70710678f
        assertEquals(expected, delta.dx, 0.05f)
        assertEquals(expected, delta.dy, 0.05f)
    }

    @Test
    fun isInsideEdgeBand_triggersCorrectly() {
        val edgeBand = 48f
        val screenWidth = 1920f
        val screenHeight = 1080f

        // Top edge
        assertTrue(CursorMath.isAtEdge(x = 500f, y = 20f, width = screenWidth, height = screenHeight, edgeBand = edgeBand))
        // Bottom edge
        assertTrue(CursorMath.isAtEdge(x = 500f, y = 1060f, width = screenWidth, height = screenHeight, edgeBand = edgeBand))
        // Left edge
        assertTrue(CursorMath.isAtEdge(x = 10f, y = 500f, width = screenWidth, height = screenHeight, edgeBand = edgeBand))
        // Right edge
        assertTrue(CursorMath.isAtEdge(x = 1900f, y = 500f, width = screenWidth, height = screenHeight, edgeBand = edgeBand))
        // Center
        assertFalse(CursorMath.isAtEdge(x = 960f, y = 540f, width = screenWidth, height = screenHeight, edgeBand = edgeBand))
    }

    @Test
    fun computeEdgeScroll_pushingOutward_returnsNonZeroScroll() {
        val scroll = CursorMath.computeEdgeScroll(
            x = 960f,
            y = 1070f, // at bottom edge
            width = 1920f,
            height = 1080f,
            dirMask = CursorMath.DIR_DOWN, // pushing down
            edgeBand = 48f,
            baseScrollAmount = 25f
        )
        assertTrue("Vertical scroll must be negative (content moves up / scroll down)", scroll.vScroll < 0f)
        assertEquals(0f, scroll.hScroll, 0.01f)
    }

    @Test
    fun computeEdgeScroll_pushingInward_returnsZeroScroll() {
        val scroll = CursorMath.computeEdgeScroll(
            x = 960f,
            y = 1070f, // at bottom edge
            width = 1920f,
            height = 1080f,
            dirMask = CursorMath.DIR_UP, // pushing inward/up
            edgeBand = 48f,
            baseScrollAmount = 25f
        )
        assertEquals(0f, scroll.vScroll, 0.01f)
        assertEquals(0f, scroll.hScroll, 0.01f)
    }

    @Test
    fun computeRampedEdgeScroll_acceleratesOverTime() {
        val outInitial = FloatArray(2)
        CursorMath.computeRampedEdgeScroll(
            x = 960f,
            y = 1070f,
            width = 1920f,
            height = 1080f,
            dirMask = CursorMath.DIR_DOWN,
            edgeHeldMs = 0L,
            edgeBand = 48f,
            baseScrollAmount = 20f,
            maxScrollAmount = 60f,
            rampDurationMs = 500L,
            out = outInitial
        )
        assertEquals(-20f, outInitial[1], 0.01f)

        val outRamped = FloatArray(2)
        CursorMath.computeRampedEdgeScroll(
            x = 960f,
            y = 1070f,
            width = 1920f,
            height = 1080f,
            dirMask = CursorMath.DIR_DOWN,
            edgeHeldMs = 500L,
            edgeBand = 48f,
            baseScrollAmount = 20f,
            maxScrollAmount = 60f,
            rampDurationMs = 500L,
            out = outRamped
        )
        assertEquals(-60f, outRamped[1], 0.01f)
    }

    @Test
    fun computeDirectScroll_mapsAllFourDirectionsAndRamps() {
        val out = FloatArray(2)
        CursorMath.computeDirectScroll(CursorMath.DIR_UP or CursorMath.DIR_RIGHT, 0L, 0.25f, 0.85f, 450L, out)
        assertEquals(-0.25f, out[0], 0.01f)
        assertEquals(0.25f, out[1], 0.01f)

        CursorMath.computeDirectScroll(CursorMath.DIR_DOWN or CursorMath.DIR_LEFT, 450L, 0.25f, 0.85f, 450L, out)
        assertEquals(0.85f, out[0], 0.01f)
        assertEquals(-0.85f, out[1], 0.01f)
    }
}
