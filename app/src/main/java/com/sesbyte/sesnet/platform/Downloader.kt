package com.sesbyte.sesnet.platform

import java.io.File

/**
 * Platform abstraction for on-demand HTTP and data-URI file streaming (Section 4.4).
 */
interface Downloader {
    suspend fun download(
        url: String,
        userAgent: String?,
        cookies: String?,
        targetFile: File,
        referer: String? = null,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<Unit>

    fun cancel(downloadId: String)
}
