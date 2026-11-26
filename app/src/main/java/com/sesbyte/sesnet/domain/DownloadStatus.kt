package com.sesbyte.sesnet.domain

import kotlinx.serialization.Serializable

/**
 * Status of an individual download task.
 */
@Serializable
enum class DownloadStatus {
    PENDING,
    DOWNLOADING,
    COMPLETED,
    FAILED,
    CANCELLED
}
