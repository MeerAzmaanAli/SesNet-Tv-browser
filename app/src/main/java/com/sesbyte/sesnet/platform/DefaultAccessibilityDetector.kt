package com.sesbyte.sesnet.platform

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.view.accessibility.AccessibilityManager

/**
 * Default implementation of [AccessibilityDetector] inspecting system [AccessibilityManager] (HFR-37).
 */
class DefaultAccessibilityDetector(
    private val context: Context? = null,
    private val stateProvider: () -> AccessibilityState = {
        val manager = context?.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        if (manager == null || !manager.isEnabled) {
            AccessibilityState(isEnabled = false, isTouchExplorationEnabled = false, spokenServicesCount = 0)
        } else {
            val spoken = try {
                manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_SPOKEN).size
            } catch (_: Exception) {
                0
            }
            AccessibilityState(
                isEnabled = manager.isEnabled,
                isTouchExplorationEnabled = manager.isTouchExplorationEnabled,
                spokenServicesCount = spoken
            )
        }
    }
) : AccessibilityDetector {

    data class AccessibilityState(
        val isEnabled: Boolean,
        val isTouchExplorationEnabled: Boolean,
        val spokenServicesCount: Int
    )

    override fun isTalkBackActive(): Boolean {
        val state = stateProvider()
        if (!state.isEnabled) return false
        return state.isTouchExplorationEnabled || state.spokenServicesCount > 0
    }
}
