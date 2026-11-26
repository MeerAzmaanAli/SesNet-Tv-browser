package com.sesbyte.sesnet.domain

import kotlinx.serialization.Serializable

/**
 * Origin-specific display and rendering preferences (Section 4.6, FR-17, FR-18).
 *
 * @param userAgentMode User-agent override mode for this origin.
 * @param zoomPercent Percentage zoom factor (50 to 300, default 100).
 */
@Serializable
data class SiteSettings(
    val userAgentMode: UserAgentMode = UserAgentMode.AUTO,
    val zoomPercent: Int = 100
)
