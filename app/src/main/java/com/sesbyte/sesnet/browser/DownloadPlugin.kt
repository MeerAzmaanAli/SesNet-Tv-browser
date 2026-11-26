package com.sesbyte.sesnet.browser

import com.sesbyte.sesnet.data.DownloadRepository
import com.sesbyte.sesnet.domain.DownloadItem
import com.sesbyte.sesnet.domain.DownloadNotification
import com.sesbyte.sesnet.domain.DownloadNotificationType
import com.sesbyte.sesnet.domain.DownloadSanitizer
import com.sesbyte.sesnet.domain.DownloadStatus
import com.sesbyte.sesnet.platform.Downloader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * On-demand plugin managing downloads lifecycle, background streaming, and repository updates.
 *
 * Maintains zero persistent threads or services when no downloads are active.
 */
class DownloadPlugin(
    private val downloadRepository: DownloadRepository,
    private val downloader: Downloader,
    private val downloadsDir: File,
    private val pluginScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
) {

    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val _activeDownloads = MutableStateFlow<Map<String, DownloadItem>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, DownloadItem>> = _activeDownloads.asStateFlow()

    private val _latestNotification = MutableStateFlow<DownloadNotification?>(null)
    val latestNotification: StateFlow<DownloadNotification?> = _latestNotification.asStateFlow()

    fun clearNotification() {
        _latestNotification.value = null
    }

    fun startDownload(
        url: String,
        candidateName: String?,
        contentDisposition: String?,
        mimeType: String?,
        contentLength: Long,
        userAgent: String?,
        cookies: String?,
        referer: String? = null
    ): String {
        val id = UUID.randomUUID().toString()
        val safeFileName = DownloadSanitizer.sanitizeFileName(contentDisposition, candidateName ?: url, mimeType)
        val targetFile = File(downloadsDir, safeFileName)

        val item = DownloadItem(
            id = id,
            url = url,
            fileName = safeFileName,
            filePath = targetFile.absolutePath,
            mimeType = mimeType ?: "application/octet-stream",
            totalBytes = contentLength,
            downloadedBytes = 0L,
            status = DownloadStatus.DOWNLOADING,
            timestamp = System.currentTimeMillis()
        )

        _activeDownloads.update { it + (id to item) }
        _latestNotification.value = DownloadNotification(
            id = id,
            fileName = safeFileName,
            type = DownloadNotificationType.STARTED,
            message = "Starting download...",
            item = item
        )

        val job = pluginScope.launch {
            downloadRepository.addOrUpdate(item)

            val result = downloader.download(
                url = url,
                userAgent = userAgent,
                cookies = cookies,
                targetFile = targetFile,
                referer = referer,
                onProgress = { current, total ->
                    val updated = item.copy(
                        downloadedBytes = current,
                        totalBytes = if (total > 0) total else item.totalBytes,
                        status = DownloadStatus.DOWNLOADING
                    )
                    _activeDownloads.update { it + (id to updated) }
                }
            )

            val isSuccess = result.isSuccess
            val errorMsg = result.exceptionOrNull()?.message
            val fileSaved = isSuccess && targetFile.exists() && targetFile.length() > 0L
            val finalStatus = if (fileSaved) DownloadStatus.COMPLETED else DownloadStatus.FAILED
            val finalItem = item.copy(
                downloadedBytes = if (fileSaved) targetFile.length() else 0L,
                status = finalStatus,
                errorMessage = if (!fileSaved && errorMsg == null) "File failed to save on disk" else errorMsg
            )

            _activeDownloads.update { it - id }
            activeJobs.remove(id)
            downloadRepository.addOrUpdate(finalItem)

            _latestNotification.value = DownloadNotification(
                id = id,
                fileName = safeFileName,
                type = if (fileSaved) DownloadNotificationType.COMPLETED else DownloadNotificationType.FAILED,
                message = if (fileSaved) "Download complete" else (errorMsg ?: "Download failed"),
                item = finalItem
            )
        }

        activeJobs[id] = job
        return id
    }

    fun cancelDownload(id: String) {
        val job = activeJobs.remove(id)
        job?.cancel()
        downloader.cancel(id)

        _activeDownloads.update { it - id }

        pluginScope.launch {
            val item = downloadRepository.getById(id)
            if (item != null) {
                downloadRepository.addOrUpdate(item.copy(status = DownloadStatus.CANCELLED))
            }
        }
    }

    suspend fun deleteDownload(id: String): Boolean {
        cancelDownload(id)
        return downloadRepository.delete(id)
    }
}
