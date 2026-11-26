package com.sesbyte.sesnet.domain

import kotlinx.serialization.Serializable

/**
 * Model representing a Quick Access tile on the Home screen (Section 4.6, FR-01, FR-03).
 *
 * @param id Unique identifier (UUID).
 * @param title User-visible site title.
 * @param url Fully-qualified web address.
 * @param origin Normalized scheme://host[:port] for favicon and settings binding.
 * @param createdAt Creation timestamp in epoch milliseconds.
 */
@Serializable
data class QuickAccessItem(
    val id: String,
    val title: String,
    val url: String,
    val origin: String,
    val createdAt: Long
)
