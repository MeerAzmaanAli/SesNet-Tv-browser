package com.sesbyte.sesnet.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [KeyDebounceHandler] (HFR-13).
 */
class KeyDebounceHandlerTest {

    private lateinit var handler: KeyDebounceHandler

    @Before
    fun setUp() {
        handler = KeyDebounceHandler(
            debounceThresholdMs = 150L,
            longPressThresholdMs = 500L
        )
    }

    @Test
    fun onOkDown_firstPress_returnsDownPending() {
        val result = handler.onOkDown(1000L)
        assertEquals(KeyDebounceHandler.ClickResult.DOWN_PENDING, result)
    }

    @Test
    fun onOkDown_repeatedWithinDebounceThreshold_isIgnored() {
        handler.onOkDown(1000L)
        handler.onOkUp(1050L)

        // Repeated down at 1100L (only 50 ms after up)
        val debounced = handler.onOkDown(1100L)
        assertEquals(KeyDebounceHandler.ClickResult.IGNORED_DEBOUNCED, debounced)
    }

    @Test
    fun onOkDown_afterDebounceThreshold_isAccepted() {
        handler.onOkDown(1000L)
        handler.onOkUp(1050L)

        // Down at 1250L (200 ms after up > 150 ms threshold)
        val result = handler.onOkDown(1250L)
        assertEquals(KeyDebounceHandler.ClickResult.DOWN_PENDING, result)
    }

    @Test
    fun shortPress_returnsShortClick() {
        handler.onOkDown(1000L)
        // Released after 100 ms (< 500 ms)
        val result = handler.onOkUp(1100L)
        assertEquals(KeyDebounceHandler.ClickResult.SHORT_CLICK, result)
    }

    @Test
    fun longPress_heldPastThreshold_triggersLongPressAndNeverShortClick() {
        handler.onOkDown(1000L)

        // Checked at 1400L (400 ms held) -> not yet long press
        val checkEarly = handler.checkLongPress(1400L)
        assertNull(checkEarly)

        // Checked at 1550L (550 ms held >= 500 ms) -> triggers LONG_PRESS
        val checkLong = handler.checkLongPress(1550L)
        assertEquals(KeyDebounceHandler.ClickResult.LONG_PRESS, checkLong)

        // Subsequent check does not re-trigger
        assertNull(handler.checkLongPress(1600L))

        // When finally released at 1700L -> evaluates as UP_AFTER_LONG_PRESS, NOT SHORT_CLICK!
        val upResult = handler.onOkUp(1700L)
        assertEquals(KeyDebounceHandler.ClickResult.UP_AFTER_LONG_PRESS, upResult)
    }

    @Test
    fun reset_clearsInternalTiming() {
        handler.onOkDown(1000L)
        handler.reset()

        val result = handler.onOkDown(1050L)
        assertEquals(KeyDebounceHandler.ClickResult.DOWN_PENDING, result)
    }
}
