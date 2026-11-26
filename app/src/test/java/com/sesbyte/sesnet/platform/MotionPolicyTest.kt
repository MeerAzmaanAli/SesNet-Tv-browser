package com.sesbyte.sesnet.platform

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [DefaultMotionPolicy] verifying system animation scale and user settings (NFR-A4).
 */
class MotionPolicyTest {

    @Test
    fun normalScale_userPreferenceFalse_doesNotReduceMotion() {
        val policy = DefaultMotionPolicy(scaleProvider = { 1.0f })
        assertFalse(policy.isSystemAnimationDisabled())
        assertFalse(policy.shouldReduceMotion(userPreference = false))
    }

    @Test
    fun zeroScale_userPreferenceFalse_reducesMotion() {
        val policy = DefaultMotionPolicy(scaleProvider = { 0.0f })
        assertTrue(policy.isSystemAnimationDisabled())
        assertTrue(policy.shouldReduceMotion(userPreference = false))
    }

    @Test
    fun negativeScale_userPreferenceFalse_reducesMotion() {
        val policy = DefaultMotionPolicy(scaleProvider = { -1.0f })
        assertTrue(policy.isSystemAnimationDisabled())
        assertTrue(policy.shouldReduceMotion(userPreference = false))
    }

    @Test
    fun normalScale_userPreferenceTrue_reducesMotion() {
        val policy = DefaultMotionPolicy(scaleProvider = { 1.0f })
        assertFalse(policy.isSystemAnimationDisabled())
        assertTrue(policy.shouldReduceMotion(userPreference = true))
    }

    @Test
    fun customScale_respectsUserPreference() {
        val policy = DefaultMotionPolicy(scaleProvider = { 1.5f })
        assertFalse(policy.isSystemAnimationDisabled())
        assertFalse(policy.shouldReduceMotion(userPreference = false))
        assertTrue(policy.shouldReduceMotion(userPreference = true))
    }
}
