package com.sesbyte.sesnet.domain

import kotlinx.serialization.Serializable

/**
 * Visual cursor size levels (NFR-A5).
 */
@Serializable
enum class CursorSize {
    SMALL,
    MEDIUM,
    LARGE
}
