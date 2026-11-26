package com.sesbyte.sesnet.browser

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [PermissionPolicy] (HFR-23, Section 4.5).
 */
class PermissionPolicyTest {

    @Test
    fun evaluate_allowsProtectedMediaResourceOnly() {
        val requested = arrayOf(
            PermissionPolicy.RESOURCE_PROTECTED_MEDIA_ID,
            PermissionPolicy.RESOURCE_AUDIO_CAPTURE,
            PermissionPolicy.RESOURCE_VIDEO_CAPTURE
        )

        val granted = PermissionPolicy.evaluate(requested)

        assertArrayEquals(arrayOf(PermissionPolicy.RESOURCE_PROTECTED_MEDIA_ID), granted)
    }

    @Test
    fun evaluate_deniesAllWhenNoProtectedMediaRequested() {
        val requested = arrayOf(
            PermissionPolicy.RESOURCE_AUDIO_CAPTURE,
            PermissionPolicy.RESOURCE_VIDEO_CAPTURE,
            PermissionPolicy.RESOURCE_MIDI_SYSEX
        )

        val granted = PermissionPolicy.evaluate(requested)

        assertTrue(granted.isEmpty())
    }

    @Test
    fun evaluate_handlesEmptyRequest() {
        val granted = PermissionPolicy.evaluate(emptyArray())
        assertTrue(granted.isEmpty())
    }

    @Test
    fun isAllowed_verifiesProtectedMediaIdOnly() {
        assertTrue(PermissionPolicy.isAllowed(PermissionPolicy.RESOURCE_PROTECTED_MEDIA_ID))
        assertFalse(PermissionPolicy.isAllowed(PermissionPolicy.RESOURCE_AUDIO_CAPTURE))
        assertFalse(PermissionPolicy.isAllowed(PermissionPolicy.RESOURCE_VIDEO_CAPTURE))
        assertFalse(PermissionPolicy.isAllowed(PermissionPolicy.RESOURCE_MIDI_SYSEX))
        assertFalse(PermissionPolicy.isAllowed("android.webkit.resource.UNKNOWN"))
    }
}
