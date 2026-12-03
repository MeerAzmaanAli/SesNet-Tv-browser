package com.sesbyte.sesnet.input

import android.os.SystemClock
import android.view.Choreographer
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View

/**
 * High-performance virtual pointer engine driven on [Choreographer] (Section 4.5, D-008, FR-12).
 *
 * Implements:
 * - Ease-out acceleration velocity ramp over ~600 ms (NFR-A5)
 * - Ramped edge scroll for smooth reading and nested container navigation (HFR-19)
 * - NFR-P8 zero idle wakeups: starts on direction key down, stops completely when idle
 * - Rule 5 zero per-frame allocations: reuses coordinate buffers and recycled MotionEvents
 * - Direct GPU view translations (translationX, translationY) without Compose recomposition
 */
class CursorEngine(
    private val frameScheduler: FrameScheduler = DefaultFrameScheduler(),
    var screenWidth: Float = 1920f,
    var screenHeight: Float = 1080f,
    var density: Float = 1f
) : Choreographer.FrameCallback {

    var cursorX: Float = screenWidth / 2f
        private set
    var cursorY: Float = screenHeight / 2f
        private set

    var heldDirectionMask: Int = 0
        private set
    var isRunning: Boolean = false
        private set

    var cursorView: View? = null
    var targetWebView: View? = null

    var baseSpeedDp: Float = 400f
    var maxSpeedDp: Float = 1600f
    var speedMultiplier: Float = 1.0f
    var isPrecisionMode: Boolean = false
    var isScrollMode: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                reset()
                (cursorView as? CursorView)?.setScrollMode(value)
            }
        }
    var onCursorPositionChanged: ((x: Float, y: Float) -> Unit)? = null

    private var heldStartTimeNs: Long = 0L
    private var lastFrameTimeNs: Long = 0L
    private var edgeHeldStartTimeNs: Long = 0L
    private var lastHoverDispatchTimeMs: Long = 0L
    private val hoverThrottleMs: Long = 33L // ~30 Hz throttle

    // Pre-allocated buffers to guarantee zero per-frame object allocations (Rule 5, NFR-P8)
    private val moveDelta = FloatArray(2)
    private val scrollDelta = FloatArray(2)
    private val pointerProps = arrayOf(
        MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_MOUSE
        }
    )
    private val pointerCoords = arrayOf(MotionEvent.PointerCoords())

    fun updatePosition(newX: Float, newY: Float, width: Float = screenWidth, height: Float = screenHeight) {
        screenWidth = width
        screenHeight = height
        cursorX = CursorMath.clamp(newX, 0f, screenWidth)
        cursorY = CursorMath.clamp(newY, 0f, screenHeight)
        cursorView?.translationX = cursorX
        cursorView?.translationY = cursorY
        onCursorPositionChanged?.invoke(cursorX, cursorY)
    }

    /**
     * Called when a D-pad directional key is pressed down.
     */
    fun onDirectionKeyDown(dirMask: Int) {
        val wasIdle = heldDirectionMask == 0
        heldDirectionMask = heldDirectionMask or dirMask

        if (wasIdle && heldDirectionMask != 0) {
            isRunning = true
            heldStartTimeNs = System.nanoTime()
            lastFrameTimeNs = 0L
            edgeHeldStartTimeNs = 0L
            if (isScrollMode) {
                targetWebView?.let { webView ->
                    val scale = speedMultiplier * if (isPrecisionMode) 0.5f else 1.0f
                    CursorMath.computeDirectScroll(heldDirectionMask, 0L, 0.35f * scale, 0.90f * scale, 450L, scrollDelta)
                    if (scrollDelta[0] != 0f || scrollDelta[1] != 0f) injectScroll(webView, scrollDelta[1], scrollDelta[0])
                }
                lastFrameTimeNs = heldStartTimeNs
            }
            frameScheduler.postFrame(this)
        }
    }

    /**
     * Called when a D-pad directional key is released.
     */
    fun onDirectionKeyUp(dirMask: Int) {
        heldDirectionMask = heldDirectionMask and dirMask.inv()
        if (heldDirectionMask == 0) {
            isRunning = false
            edgeHeldStartTimeNs = 0L
            frameScheduler.removeFrame(this)
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!isRunning || heldDirectionMask == 0) {
            isRunning = false
            edgeHeldStartTimeNs = 0L
            return
        }

        val deltaTimeSec = if (lastFrameTimeNs == 0L) {
            0.01666f
        } else {
            val rawDelta = (frameTimeNanos - lastFrameTimeNs) / 1_000_000_000f
            CursorMath.clamp(rawDelta, 0.001f, 0.05f)
        }

        val elapsedHeldMs = (frameTimeNanos - heldStartTimeNs) / 1_000_000L
        if (isScrollMode) {
            targetWebView?.let { webView ->
                val scale = (deltaTimeSec / 0.01666f) * speedMultiplier * if (isPrecisionMode) 0.5f else 1.0f
                CursorMath.computeDirectScroll(heldDirectionMask, elapsedHeldMs, 0.25f * scale, 0.85f * scale, 450L, scrollDelta)
                if (scrollDelta[0] != 0f || scrollDelta[1] != 0f) injectScroll(webView, scrollDelta[1], scrollDelta[0])
            }
            lastFrameTimeNs = frameTimeNanos
            if (isRunning && heldDirectionMask != 0) frameScheduler.postFrame(this)
            return
        }

        val precisionScale = if (isPrecisionMode) 0.35f else 1.0f
        val currentSpeed = CursorMath.computeSpeed(
            elapsedHeldMs = elapsedHeldMs,
            baseSpeed = baseSpeedDp * density,
            maxSpeed = maxSpeedDp * density
        ) * speedMultiplier * precisionScale

        // Zero-allocation displacement calculation
        CursorMath.computeMovement(heldDirectionMask, currentSpeed, deltaTimeSec, moveDelta)

        cursorX = CursorMath.clamp(cursorX + moveDelta[0], 0f, screenWidth)
        cursorY = CursorMath.clamp(cursorY + moveDelta[1], 0f, screenHeight)

        cursorView?.translationX = cursorX
        cursorView?.translationY = cursorY
        onCursorPositionChanged?.invoke(cursorX, cursorY)

        val currentTimeMs = frameTimeNanos / 1_000_000L
        targetWebView?.let { webView ->
            injectHover(webView, currentTimeMs)

            // Check edge scroll with acceleration ramp (HFR-19)
            val edgeBand = 48f * density
            if (CursorMath.isAtEdge(cursorX, cursorY, screenWidth, screenHeight, edgeBand)) {
                if (edgeHeldStartTimeNs == 0L) {
                    edgeHeldStartTimeNs = frameTimeNanos
                }
                val edgeHeldMs = (frameTimeNanos - edgeHeldStartTimeNs) / 1_000_000L
                CursorMath.computeRampedEdgeScroll(
                    cursorX,
                    cursorY,
                    screenWidth,
                    screenHeight,
                    heldDirectionMask,
                    edgeHeldMs,
                    edgeBand,
                    0.20f,
                    0.65f,
                    500L,
                    scrollDelta
                )
                if (scrollDelta[0] != 0f || scrollDelta[1] != 0f) {
                    injectScroll(webView, scrollDelta[1], scrollDelta[0])
                } else {
                    edgeHeldStartTimeNs = 0L
                }
            } else {
                edgeHeldStartTimeNs = 0L
            }
        }

        lastFrameTimeNs = frameTimeNanos

        if (isRunning && heldDirectionMask != 0) {
            frameScheduler.postFrame(this)
        }
    }

    fun injectHover(targetView: View, currentTime: Long = SystemClock.uptimeMillis()): Boolean {
        if (currentTime - lastHoverDispatchTimeMs < hoverThrottleMs) {
            return false
        }
        lastHoverDispatchTimeMs = currentTime

        val event = MotionEvent.obtain(
            currentTime,
            currentTime,
            MotionEvent.ACTION_HOVER_MOVE,
            cursorX,
            cursorY,
            0
        ).apply {
            source = InputDevice.SOURCE_MOUSE
        }

        return try {
            targetView.dispatchGenericMotionEvent(event)
        } finally {
            event.recycle()
        }
    }

    fun injectTouchDown(targetView: View, downTime: Long = SystemClock.uptimeMillis()): Boolean {
        val event = MotionEvent.obtain(
            downTime,
            downTime,
            MotionEvent.ACTION_DOWN,
            cursorX,
            cursorY,
            0
        ).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }

        return try {
            targetView.dispatchTouchEvent(event)
        } finally {
            event.recycle()
        }
    }

    fun injectTouchUp(targetView: View, downTime: Long, eventTime: Long = SystemClock.uptimeMillis()): Boolean {
        val event = MotionEvent.obtain(
            downTime,
            eventTime,
            MotionEvent.ACTION_UP,
            cursorX,
            cursorY,
            0
        ).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }

        return try {
            targetView.dispatchTouchEvent(event)
        } finally {
            event.recycle()
        }
    }

    fun injectScroll(targetView: View, vScroll: Float, hScroll: Float = 0f): Boolean {
        val now = SystemClock.uptimeMillis()
        pointerCoords[0].apply {
            x = cursorX
            y = cursorY
            setAxisValue(MotionEvent.AXIS_VSCROLL, vScroll)
            setAxisValue(MotionEvent.AXIS_HSCROLL, hScroll)
        }

        val event = MotionEvent.obtain(
            now, now, MotionEvent.ACTION_SCROLL, 1,
            pointerProps, pointerCoords, 0, 0, 1f, 1f, 0, 0,
            InputDevice.SOURCE_MOUSE, 0
        )

        return try {
            targetView.dispatchGenericMotionEvent(event)
        } finally {
            event.recycle()
        }
    }

    fun reset() {
        heldDirectionMask = 0
        isRunning = false
        edgeHeldStartTimeNs = 0L
        frameScheduler.removeFrame(this)
        lastFrameTimeNs = 0L
    }
}
