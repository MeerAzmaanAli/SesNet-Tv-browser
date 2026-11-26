package com.sesbyte.sesnet.platform

/**
 * Evaluates motion policy based on system animation scale and user preferences (NFR-A4, Section 4.10).
 *
 * Reduced motion eliminates or snaps animations across the user interface.
 */
interface MotionPolicy {
    fun isSystemAnimationDisabled(): Boolean
    fun shouldReduceMotion(userPreference: Boolean): Boolean
}
