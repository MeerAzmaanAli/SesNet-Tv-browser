package com.sesbyte.sesnet.input

import android.view.Choreographer

/**
 * Default [FrameScheduler] scheduling frame callbacks on the system [Choreographer].
 */
class DefaultFrameScheduler : FrameScheduler {

    override fun postFrame(callback: Choreographer.FrameCallback) {
        Choreographer.getInstance().postFrameCallback(callback)
    }

    override fun removeFrame(callback: Choreographer.FrameCallback) {
        Choreographer.getInstance().removeFrameCallback(callback)
    }
}
