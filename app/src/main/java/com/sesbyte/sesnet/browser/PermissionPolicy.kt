package com.sesbyte.sesnet.browser

/**
 * Pure permission policy evaluator for WebView permission requests (HFR-23, Section 4.5).
 *
 * Camera, microphone, and location are denied by default.
 * Protected media identifier (DRM / Widevine / EME) is allowed so protected video playback succeeds.
 */
object PermissionPolicy {
    const val RESOURCE_PROTECTED_MEDIA_ID = "android.webkit.resource.PROTECTED_MEDIA_ID"
    const val RESOURCE_AUDIO_CAPTURE = "android.webkit.resource.AUDIO_CAPTURE"
    const val RESOURCE_VIDEO_CAPTURE = "android.webkit.resource.VIDEO_CAPTURE"
    const val RESOURCE_MIDI_SYSEX = "android.webkit.resource.MIDI_SYSEX"

    /**
     * Filters requested resources, retaining only allowed resources (DRM).
     */
    fun evaluate(requestedResources: Array<String>): Array<String> {
        return requestedResources.filter { isAllowed(it) }.toTypedArray()
    }

    /**
     * Checks if an individual resource is allowed under the TV permission policy.
     */
    fun isAllowed(resource: String): Boolean {
        return resource == RESOURCE_PROTECTED_MEDIA_ID
    }
}
