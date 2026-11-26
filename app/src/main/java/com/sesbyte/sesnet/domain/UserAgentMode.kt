package com.sesbyte.sesnet.domain

import kotlinx.serialization.Serializable

/**
 * Per-site User-Agent emulation mode (FR-17, HFR-27).
 */
@Serializable
enum class UserAgentMode {
    AUTO,
    TV,
    DESKTOP,
    MOBILE
}
