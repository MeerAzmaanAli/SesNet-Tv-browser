package com.sesbyte.sesnet.input

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [BackExitGuard] (FR-21, HFR-11).
 */
class BackExitGuardTest {

    private lateinit var guard: BackExitGuard

    @Before
    fun setUp() {
        guard = BackExitGuard(doublePressThresholdMs = 2000L)
    }

    @Test
    fun firstPress_returnsWarnExit() {
        val result = guard.onBackPress(currentTimeMs = 1000L)
        assertEquals(BackExitGuard.Result.WARN_EXIT, result)
    }

    @Test
    fun secondPressWithinThreshold_returnsConfirmedExit() {
        guard.onBackPress(currentTimeMs = 1000L)
        val result = guard.onBackPress(currentTimeMs = 2500L) // 1500 ms elapsed, < 2000 ms

        assertEquals(BackExitGuard.Result.CONFIRMED_EXIT, result)
    }

    @Test
    fun secondPressAfterThreshold_returnsWarnExit() {
        guard.onBackPress(currentTimeMs = 1000L)
        val result = guard.onBackPress(currentTimeMs = 3500L) // 2500 ms elapsed, > 2000 ms

        assertEquals(BackExitGuard.Result.WARN_EXIT, result)
    }

    @Test
    fun reset_clearsPreviousPressTimestamp() {
        guard.onBackPress(currentTimeMs = 1000L)
        guard.reset()
        val result = guard.onBackPress(currentTimeMs = 1500L)

        assertEquals(BackExitGuard.Result.WARN_EXIT, result)
    }
}
