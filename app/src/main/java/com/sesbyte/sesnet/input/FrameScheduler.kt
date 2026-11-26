package com.sesbyte.sesnet.input

import android.view.Choreographer

/**
 * Abstraction for Choreographer frame scheduling to decouple engine physics for JVM unit tests (NFR-P8).
 */
interface FrameScheduler {
    fun postFrame(callback: Choreographer.FrameCallback)
    fun removeFrame(callback: Choreographer.FrameCallback)
}
