package com.sesbyte.sesnet.browser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [ProgressThrottler] (FR-10, Section 4.5).
 */
class ProgressThrottlerTest {

    private lateinit var throttler: ProgressThrottler
    private var currentTime: Long = 1000L

    @Before
    fun setUp() {
        currentTime = 1000L
        throttler = ProgressThrottler(
            minIntervalMs = 100L,
            minDeltaPercent = 5,
            clock = { currentTime }
        )
    }

    @Test
    fun shouldEmit_alwaysAllowsStartZeroAndCompletionHundred() {
        assertTrue("0% must emit immediately", throttler.shouldEmit(0, currentTime))
        assertTrue("100% must emit immediately", throttler.shouldEmit(100, currentTime))
    }

    @Test
    fun shouldEmit_firstIntermediateProgressEmits() {
        assertTrue("Progress with delta >= 5% must emit", throttler.shouldEmit(10, currentTime))
    }

    @Test
    fun shouldEmit_smallProgressBelowThresholdThrottles() {
        assertFalse("Small progress below 5% without time elapsed throttles", throttler.shouldEmit(3, currentTime))
    }

    @Test
    fun shouldEmit_deltaThresholdEnforced() {
        // Emit initial 10%
        assertTrue(throttler.shouldEmit(10, currentTime))

        // Small delta (+2%) within 10 ms should be throttled
        currentTime += 10L
        assertFalse("+2% delta within 10 ms should throttle", throttler.shouldEmit(12, currentTime))

        // Small delta (+4%) within 50 ms should be throttled
        currentTime += 40L
        assertFalse("+4% delta total within 50 ms should throttle", throttler.shouldEmit(14, currentTime))

        // Delta reaching +5% (+5 from last emitted 10% -> 15%) should emit immediately
        currentTime += 10L
        assertTrue("Delta of 5% must emit", throttler.shouldEmit(15, currentTime))
    }

    @Test
    fun shouldEmit_timeIntervalThresholdEnforced() {
        // Emit initial 20%
        assertTrue(throttler.shouldEmit(20, currentTime))

        // Delta of only +1% (21%), but 50 ms elapsed -> throttled
        currentTime += 50L
        assertFalse("50 ms elapsed (< 100 ms) with small delta should throttle", throttler.shouldEmit(21, currentTime))

        // At 100 ms elapsed, even +1% (21%) should emit
        currentTime += 50L // total 100 ms elapsed
        assertTrue("100 ms elapsed must emit even on small delta", throttler.shouldEmit(21, currentTime))
    }

    @Test
    fun shouldEmit_resetsProperlyOnNewPage() {
        // Emit 80%
        assertTrue(throttler.shouldEmit(80, currentTime))

        // Reset for new page load
        throttler.reset()

        // 10% on new page must emit even though delta from 80% is negative
        currentTime += 10L
        assertTrue("After reset, first progress should emit immediately", throttler.shouldEmit(10, currentTime))
    }

    @Test
    fun shouldEmit_completionHundredAlwaysEmitsRegardlessOfDelta() {
        assertTrue(throttler.shouldEmit(98, currentTime))
        currentTime += 5L // only 5 ms elapsed, delta only 2%
        assertTrue("100% must always emit immediately", throttler.shouldEmit(100, currentTime))
    }
}
