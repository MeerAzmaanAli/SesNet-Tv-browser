package com.sesbyte.sesnet.domain

import kotlinx.serialization.Serializable

/**
 * Visual cursor contrast color schemes (NFR-A5).
 */
@Serializable
enum class CursorColor {
    DEFAULT,
    HIGH_CONTRAST
}
