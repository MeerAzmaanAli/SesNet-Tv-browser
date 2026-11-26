package com.sesbyte.sesnet.performance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [JankMonitor] verifying frame pacing and frozen frame detection (NFR-P1).
 */
class JankMonitorTest {

    @Test
    fun smoothFrames_reportsZeroJank() {
        val monitor = JankMonitor()
        repeat(100) {
            monitor.onFrame(16_000_000L) // 16 ms < 16.67 ms
        }
        assertEquals(100L, monitor.totalFrames)
        assertEquals(0L, monitor.jankFrames)
        assertEquals(0L, monitor.frozenFrames)
        assertEquals(0.0f, monitor.jankPercentage, 0.001f)
        assertTrue(monitor.isWithinBudget())
    }

    @Test
    fun underOnePercentJank_satisfiesBudget() {
        val monitor = JankMonitor()
        repeat(995) {
            monitor.onFrame(15_000_000L)
        }
        repeat(5) {
            monitor.onFrame(25_000_000L) // 25 ms jank
        }
        assertEquals(1000L, monitor.totalFrames)
        assertEquals(5L, monitor.jankFrames)
        assertEquals(0L, monitor.frozenFrames)
        assertEquals(0.5f, monitor.jankPercentage, 0.001f)
        assertTrue(monitor.isWithinBudget())
    }

    @Test
    fun overOnePercentJank_failsBudget() {
        val monitor = JankMonitor()
        repeat(98) {
            monitor.onFrame(15_000_000L)
        }
        repeat(2) {
            monitor.onFrame(30_000_000L) // 2% jank
        }
        assertEquals(100L, monitor.totalFrames)
        assertEquals(2L, monitor.jankFrames)
        assertEquals(2.0f, monitor.jankPercentage, 0.001f)
        assertFalse(monitor.isWithinBudget())
    }

    @Test
    fun frozenFrame_failsBudgetImmediately() {
        val monitor = JankMonitor()
        repeat(99) {
            monitor.onFrame(15_000_000L)
        }
        monitor.onFrame(750_000_000L) // 750 ms > 700 ms frozen frame
        assertEquals(100L, monitor.totalFrames)
        assertEquals(1L, monitor.frozenFrames)
        assertEquals(1L, monitor.jankFrames)
        assertFalse(monitor.isWithinBudget())
    }

    @Test
    fun reset_clearsAllMetrics() {
        val monitor = JankMonitor()
        monitor.onFrame(800_000_000L)
        monitor.reset()
        assertEquals(0L, monitor.totalFrames)
        assertEquals(0L, monitor.jankFrames)
        assertEquals(0L, monitor.frozenFrames)
        assertEquals(0.0f, monitor.jankPercentage, 0.001f)
    }
}
