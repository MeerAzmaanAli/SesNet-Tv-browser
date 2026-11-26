package com.sesbyte.sesnet.domain

import kotlinx.serialization.Serializable

/**
 * Saved state of the browsing session for process death recovery (Section 4.6, HFR-02).
 *
 * @param lastUrl The last visited web URL.
 * @param mode Active navigation mode ("POINTER" or "FOCUS").
 * @param zoom Zoom percentage active when state was saved.
 * @param savedAt Epoch millisecond timestamp of save.
 */
@Serializable
data class SessionState(
    val lastUrl: String? = null,
    val mode: String = "POINTER",
    val zoom: Int = 100,
    val savedAt: Long = 0L
)
