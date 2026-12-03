package com.sesbyte.sesnet.input

import android.view.Choreographer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [CursorEngine] lifecycle, Choreographer dispatch, and acceleration (FR-12, NFR-P8).
 */
class CursorEngineTest {

    private class TestFrameScheduler : FrameScheduler {
        var activeCallback: Choreographer.FrameCallback? = null
        var postCount: Int = 0
        var removeCount: Int = 0

        override fun postFrame(callback: Choreographer.FrameCallback) {
            activeCallback = callback
            postCount++
        }

        override fun removeFrame(callback: Choreographer.FrameCallback) {
            if (activeCallback == callback) {
                activeCallback = null
            }
            removeCount++
        }

        fun tick(frameTimeNs: Long) {
            val cb = activeCallback
            activeCallback = null
            cb?.doFrame(frameTimeNs)
        }
    }

    private lateinit var scheduler: TestFrameScheduler
    private lateinit var engine: CursorEngine

    @Before
    fun setUp() {
        scheduler = TestFrameScheduler()
        engine = CursorEngine(
            frameScheduler = scheduler,
            screenWidth = 1920f,
            screenHeight = 1080f,
            density = 1f
        )
    }

    @Test
    fun initialState_isIdleAndCentered() {
        assertFalse(engine.isRunning)
        assertEquals(960f, engine.cursorX, 0.01f)
        assertEquals(540f, engine.cursorY, 0.01f)
        assertEquals(0, scheduler.postCount)
    }

    @Test
    fun directionKeyDown_startsFrameLoop() {
        engine.onDirectionKeyDown(CursorMath.DIR_RIGHT)

        assertTrue(engine.isRunning)
        assertEquals(1, scheduler.postCount)
        assertTrue(scheduler.activeCallback != null)
    }

    @Test
    fun frameTick_movesCursorRight() {
        engine.onDirectionKeyDown(CursorMath.DIR_RIGHT)

        val t0 = 1_000_000_000L
        scheduler.tick(t0)

        // 16.6 ms frame (60 fps)
        val t1 = t0 + 16_666_667L
        scheduler.tick(t1)

        assertTrue("Cursor should move right", engine.cursorX > 960f)
        assertEquals("Y should not change on pure horizontal movement", 540f, engine.cursorY, 0.01f)
        assertTrue("Loop should schedule next frame while key held", scheduler.activeCallback != null)
    }

    @Test
    fun directionKeyUp_stopsFrameLoopWhenNoneHeld() {
        engine.onDirectionKeyDown(CursorMath.DIR_RIGHT)
        assertTrue(engine.isRunning)

        engine.onDirectionKeyUp(CursorMath.DIR_RIGHT)
        assertFalse("Engine should stop when no keys held", engine.isRunning)

        // Ticking after key up does not re-schedule
        scheduler.tick(2_000_000_000L)
        assertFalse(engine.isRunning)
        assertEquals(null, scheduler.activeCallback)
    }

    @Test
    fun multipleKeysHeld_combinesDirectionsDiagonally() {
        engine.onDirectionKeyDown(CursorMath.DIR_RIGHT)
        engine.onDirectionKeyDown(CursorMath.DIR_DOWN)

        val t0 = 1_000_000_000L
        scheduler.tick(t0)
        scheduler.tick(t0 + 16_666_667L)

        assertTrue("Cursor should move right", engine.cursorX > 960f)
        assertTrue("Cursor should move down", engine.cursorY > 540f)

        // Release one key, still moving right
        engine.onDirectionKeyUp(CursorMath.DIR_DOWN)
        assertTrue("Still running while RIGHT held", engine.isRunning)

        engine.onDirectionKeyUp(CursorMath.DIR_RIGHT)
        assertFalse("Stopped when both released", engine.isRunning)
    }

    @Test
    fun cursorClamping_preventsLeavingScreenBounds() {
        engine.updatePosition(1950f, -50f, 1920f, 1080f)

        assertEquals(1920f, engine.cursorX, 0.01f)
        assertEquals(0f, engine.cursorY, 0.01f)
    }

    @Test
    fun precisionMode_reducesVelocity() {
        engine.isPrecisionMode = true
        engine.onDirectionKeyDown(CursorMath.DIR_RIGHT)

        val t0 = 1_000_000_000L
        scheduler.tick(t0)
        scheduler.tick(t0 + 16_666_667L)

        val normalEngine = CursorEngine(frameScheduler = scheduler, screenWidth = 1920f, screenHeight = 1080f, density = 1f)
        normalEngine.onDirectionKeyDown(CursorMath.DIR_RIGHT)
        scheduler.tick(t0)
        scheduler.tick(t0 + 16_666_667L)

        val precisionDelta = engine.cursorX - 960f
        val normalDelta = normalEngine.cursorX - 960f

        assertTrue("Precision movement should be significantly slower", precisionDelta < normalDelta * 0.5f)
    }

    @Test
    fun reset_clearsHeldDirectionsAndStopsScheduler() {
        engine.onDirectionKeyDown(CursorMath.DIR_UP)
        assertTrue(engine.isRunning)

        engine.reset()

        assertFalse(engine.isRunning)
        assertEquals(0, engine.heldDirectionMask)
    }

    @Test
    fun cursorPositionChanged_callbackNotifiedOnPositionUpdateAndFrame() {
        var notifiedX = -1f
        var notifiedY = -1f
        engine.onCursorPositionChanged = { x, y ->
            notifiedX = x
            notifiedY = y
        }

        engine.updatePosition(100f, 200f)
        assertEquals(100f, notifiedX, 0.01f)
        assertEquals(200f, notifiedY, 0.01f)

        engine.onDirectionKeyDown(CursorMath.DIR_RIGHT)
        scheduler.tick(1_000_000_000L)
        scheduler.tick(1_016_666_667L)
        assertTrue(notifiedX > 100f)
    }

    @Test
    fun keyUp_clearsUpDirection_allowingSubsequentDownMovement() {
        engine.onDirectionKeyDown(CursorMath.DIR_UP)
        assertEquals(CursorMath.DIR_UP, engine.heldDirectionMask)

        // Key up releases UP direction
        engine.onDirectionKeyUp(CursorMath.DIR_UP)
        assertEquals(0, engine.heldDirectionMask)

        // DOWN key now properly moves cursor downward
        engine.onDirectionKeyDown(CursorMath.DIR_DOWN)
        val t0 = 1_000_000_000L
        scheduler.tick(t0)
        scheduler.tick(t0 + 16_666_667L)

        assertTrue("Cursor should move downward", engine.cursorY > 540f)
        assertEquals("X should not change on pure downward movement", 960f, engine.cursorX, 0.01f)
    }

    @Test
    fun scrollMode_keepsCursorAnchoredWhileScrolling() {
        engine.updatePosition(960f, 540f)
        engine.isScrollMode = true

        engine.onDirectionKeyDown(CursorMath.DIR_DOWN)
        val t0 = 1_000_000_000L
        scheduler.tick(t0)
        scheduler.tick(t0 + 16_666_667L)

        assertEquals(960f, engine.cursorX, 0.01f)
        assertEquals(540f, engine.cursorY, 0.01f)
    }
}
