package com.sesbyte.sesnet.platform

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JUnit unit tests for [DefaultAccessibilityDetector] verifying TalkBack and screen reader detection (HFR-37).
 */
class AccessibilityDetectorTest {

    @Test
    fun isTalkBackActive_whenDisabled_returnsFalse() {
        val detector = DefaultAccessibilityDetector(
            context = null,
            stateProvider = {
                DefaultAccessibilityDetector.AccessibilityState(
                    isEnabled = false,
                    isTouchExplorationEnabled = false,
                    spokenServicesCount = 0
                )
            }
        )
        assertFalse(detector.isTalkBackActive())
    }

    @Test
    fun isTalkBackActive_whenTouchExplorationEnabled_returnsTrue() {
        val detector = DefaultAccessibilityDetector(
            context = null,
            stateProvider = {
                DefaultAccessibilityDetector.AccessibilityState(
                    isEnabled = true,
                    isTouchExplorationEnabled = true,
                    spokenServicesCount = 0
                )
            }
        )
        assertTrue(detector.isTalkBackActive())
    }

    @Test
    fun isTalkBackActive_whenSpokenServicesEnabled_returnsTrue() {
        val detector = DefaultAccessibilityDetector(
            context = null,
            stateProvider = {
                DefaultAccessibilityDetector.AccessibilityState(
                    isEnabled = true,
                    isTouchExplorationEnabled = false,
                    spokenServicesCount = 1
                )
            }
        )
        assertTrue(detector.isTalkBackActive())
    }

    @Test
    fun isTalkBackActive_whenEnabledButNoSpokenOrExploration_returnsFalse() {
        val detector = DefaultAccessibilityDetector(
            context = null,
            stateProvider = {
                DefaultAccessibilityDetector.AccessibilityState(
                    isEnabled = true,
                    isTouchExplorationEnabled = false,
                    spokenServicesCount = 0
                )
            }
        )
        assertFalse(detector.isTalkBackActive())
    }
}
