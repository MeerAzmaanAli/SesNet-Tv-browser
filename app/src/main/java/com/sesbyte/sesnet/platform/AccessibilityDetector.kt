package com.sesbyte.sesnet.platform

/**
 * Detects whether an active screen reader or spoken feedback service (TalkBack) is enabled (HFR-37).
 */
interface AccessibilityDetector {

    /**
     * Returns true if a screen reader (e.g. TalkBack) or touch exploration is active.
     */
    fun isTalkBackActive(): Boolean
}
