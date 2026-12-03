package com.sesbyte.sesnet.input

/**
 * Pure math calculations for the virtual TV pointer cursor (Section 4.4, 4.5).
 * Contains zero UI/Android framework coupling for JVM testability.
 */
object CursorMath {

    const val DIR_NONE = 0
    const val DIR_UP = 1
    const val DIR_DOWN = 2
    const val DIR_LEFT = 4
    const val DIR_RIGHT = 8

    private const val INV_SQRT2 = 0.70710678118f // 1 / sqrt(2)

    data class CursorDelta(val dx: Float, val dy: Float)
    data class ScrollDelta(val hScroll: Float, val vScroll: Float)

    /**
     * Clamps a coordinate between min and max bounds.
     */
    fun clamp(value: Float, min: Float, max: Float): Float {
        return when {
            value < min -> min
            value > max -> max
            else -> value
        }
    }

    /**
     * Computes accelerated speed using an ease-out quadratic ramp curve (1 - (1-t)^2).
     */
    fun computeSpeed(
        elapsedHeldMs: Long,
        baseSpeed: Float,
        maxSpeed: Float,
        rampDurationMs: Long = 600L
    ): Float {
        if (rampDurationMs <= 0L || elapsedHeldMs >= rampDurationMs) {
            return maxSpeed
        }
        if (elapsedHeldMs <= 0L) {
            return baseSpeed
        }

        val t = elapsedHeldMs.toFloat() / rampDurationMs.toFloat()
        val factor = 1.0f - (1.0f - t) * (1.0f - t)
        return baseSpeed + (maxSpeed - baseSpeed) * factor
    }

    /**
     * Zero-allocation movement computation writing results directly into [out] (Rule 5, NFR-P8).
     * [out][0] = dx, [out][1] = dy.
     */
    fun computeMovement(
        dirMask: Int,
        speedPxPerSec: Float,
        deltaTimeSec: Float,
        out: FloatArray
    ) {
        var rawX = 0f
        var rawY = 0f

        if ((dirMask and DIR_LEFT) != 0) rawX -= 1f
        if ((dirMask and DIR_RIGHT) != 0) rawX += 1f
        if ((dirMask and DIR_UP) != 0) rawY -= 1f
        if ((dirMask and DIR_DOWN) != 0) rawY += 1f

        if (rawX == 0f && rawY == 0f) {
            out[0] = 0f
            out[1] = 0f
            return
        }

        val distance = speedPxPerSec * deltaTimeSec
        val isDiagonal = rawX != 0f && rawY != 0f
        val scale = if (isDiagonal) distance * INV_SQRT2 else distance

        out[0] = rawX * scale
        out[1] = rawY * scale
    }

    /**
     * Computes frame displacement based on direction mask, current speed, and delta time.
     * Automatically normalizes diagonal vectors to preserve constant velocity.
     */
    fun computeMovementDelta(
        dirMask: Int,
        speedPxPerSec: Float,
        deltaTimeSec: Float
    ): CursorDelta {
        val out = FloatArray(2)
        computeMovement(dirMask, speedPxPerSec, deltaTimeSec, out)
        return CursorDelta(dx = out[0], dy = out[1])
    }

    /**
     * Checks if coordinates fall within the edge boundary band.
     */
    fun isAtEdge(x: Float, y: Float, width: Float, height: Float, edgeBand: Float): Boolean {
        return x <= edgeBand || x >= (width - edgeBand) || y <= edgeBand || y >= (height - edgeBand)
    }

    /**
     * Zero-allocation edge scroll computation writing into [out] (out[0]=hScroll, out[1]=vScroll).
     */
    fun computeEdgeScroll(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        dirMask: Int,
        edgeBand: Float,
        baseScrollAmount: Float,
        out: FloatArray
    ) {
        var vScroll = 0f
        var hScroll = 0f

        if (y <= edgeBand && (dirMask and DIR_UP) != 0) {
            vScroll += baseScrollAmount
        }
        if (y >= (height - edgeBand) && (dirMask and DIR_DOWN) != 0) {
            vScroll -= baseScrollAmount
        }
        if (x <= edgeBand && (dirMask and DIR_LEFT) != 0) {
            hScroll += baseScrollAmount
        }
        if (x >= (width - edgeBand) && (dirMask and DIR_RIGHT) != 0) {
            hScroll -= baseScrollAmount
        }

        out[0] = hScroll
        out[1] = vScroll
    }

    /**
     * Computes edge scroll wheel delta when pushing outward into screen borders (HFR-19).
     */
    fun computeEdgeScroll(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        dirMask: Int,
        edgeBand: Float = 48f,
        baseScrollAmount: Float = 30f
    ): ScrollDelta {
        val out = FloatArray(2)
        computeEdgeScroll(x, y, width, height, dirMask, edgeBand, baseScrollAmount, out)
        return ScrollDelta(hScroll = out[0], vScroll = out[1])
    }

    /**
     * Computes ramped edge scroll accelerating smoothly while holding at screen borders (HFR-19).
     */
    fun computeRampedEdgeScroll(
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        dirMask: Int,
        edgeHeldMs: Long,
        edgeBand: Float,
        baseScrollAmount: Float,
        maxScrollAmount: Float,
        rampDurationMs: Long = 500L,
        out: FloatArray
    ) {
        val currentAmount = computeSpeed(
            elapsedHeldMs = edgeHeldMs,
            baseSpeed = baseScrollAmount,
            maxSpeed = maxScrollAmount,
            rampDurationMs = rampDurationMs
        )
        computeEdgeScroll(x, y, width, height, dirMask, edgeBand, currentAmount, out)
    }

    /**
     * Zero-allocation direct scroll computation at the anchored cursor position (out[0]=hScroll, out[1]=vScroll).
     */
    fun computeDirectScroll(
        dirMask: Int,
        scrollHeldMs: Long,
        baseScrollAmount: Float,
        maxScrollAmount: Float,
        rampDurationMs: Long = 450L,
        out: FloatArray
    ) {
        val currentAmount = computeSpeed(
            elapsedHeldMs = scrollHeldMs,
            baseSpeed = baseScrollAmount,
            maxSpeed = maxScrollAmount,
            rampDurationMs = rampDurationMs
        )
        var vScroll = 0f
        var hScroll = 0f
        if ((dirMask and DIR_UP) != 0) vScroll += currentAmount
        if ((dirMask and DIR_DOWN) != 0) vScroll -= currentAmount
        if ((dirMask and DIR_LEFT) != 0) hScroll += currentAmount
        if ((dirMask and DIR_RIGHT) != 0) hScroll -= currentAmount
        out[0] = hScroll
        out[1] = vScroll
    }
}
