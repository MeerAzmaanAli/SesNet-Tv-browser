package com.sesbyte.sesnet.platform

/**
 * Metadata for native app handoff (FR-24, D-017, Section 4.5).
 */
data class NativeAppInfo(
    val packageName: String,
    val appName: String,
    val isMandatoryHandoff: Boolean
)
