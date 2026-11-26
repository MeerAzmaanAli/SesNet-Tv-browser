package com.sesbyte.sesnet.domain

import kotlinx.serialization.Serializable

/**
 * Immutable model representing a downloaded or downloading file.
 */
@Serializable
data class DownloadItem(
    val id: String,
    val url: String,
    val fileName: String,
    val filePath: String,
    val mimeType: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val status: DownloadStatus,
    val timestamp: Long,
    val errorMessage: String? = null
)
