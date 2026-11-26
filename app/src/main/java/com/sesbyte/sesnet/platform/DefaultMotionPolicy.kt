package com.sesbyte.sesnet.platform

import android.content.ContentResolver
import android.provider.Settings

/**
 * Default implementation of [MotionPolicy] querying system animation duration scale (NFR-A4).
 *
 * When ANIMATOR_DURATION_SCALE is <= 0f or user preference is true, UI animations are eliminated.
 */
class DefaultMotionPolicy(
    private val scaleProvider: () -> Float
) : MotionPolicy {

    constructor(contentResolver: ContentResolver) : this({
        try {
            Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1.0f
            )
        } catch (_: Exception) {
            1.0f
        }
    })

    override fun isSystemAnimationDisabled(): Boolean {
        return scaleProvider() <= 0.0f
    }

    override fun shouldReduceMotion(userPreference: Boolean): Boolean {
        return userPreference || isSystemAnimationDisabled()
    }
}
