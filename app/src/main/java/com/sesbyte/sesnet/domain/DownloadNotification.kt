package com.sesbyte.sesnet.domain

import kotlinx.serialization.Serializable

/**
 * Immutable notification event emitted by [DownloadPlugin] for on-screen user feedback (FR-DL-3).
 */
@Serializable
data class DownloadNotification(
    val id: String,
    val fileName: String,
    val type: DownloadNotificationType,
    val message: String,
    val item: DownloadItem? = null,
    val timestamp: Long = System.currentTimeMillis()
)
