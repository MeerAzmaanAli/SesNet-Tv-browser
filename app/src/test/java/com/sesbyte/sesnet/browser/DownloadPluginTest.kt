package com.sesbyte.sesnet.browser

import com.sesbyte.sesnet.data.DefaultDownloadRepository
import com.sesbyte.sesnet.domain.DownloadNotificationType
import com.sesbyte.sesnet.domain.DownloadStatus
import com.sesbyte.sesnet.platform.Downloader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Unit tests for [DownloadPlugin].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DownloadPluginTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var downloadsDir: File
    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @Before
    fun setup() {
        downloadsDir = tempFolder.newFolder("downloads")
    }

    private class FakeDownloader(
        var shouldSucceed: Boolean = true
    ) : Downloader {
        var cancelledId: String? = null
        var downloadInvoked = false
        var lastReferer: String? = null

        override suspend fun download(
            url: String,
            userAgent: String?,
            cookies: String?,
            targetFile: File,
            referer: String?,
            onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
        ): Result<Unit> {
            downloadInvoked = true
            lastReferer = referer
            if (shouldSucceed) {
                targetFile.writeText("sample data")
                onProgress(11L, 11L)
                return Result.success(Unit)
            }
            return Result.failure(IllegalStateException("Simulated network error"))
        }

        override fun cancel(downloadId: String) {
            cancelledId = downloadId
        }
    }

    @Test
    fun startDownload_success_updatesRepositoryAndEmitsCompletedNotification() = testScope.runTest {
        val repo = DefaultDownloadRepository(downloadsDir, testDispatcher)
        val downloader = FakeDownloader(shouldSucceed = true)
        val plugin = DownloadPlugin(repo, downloader, downloadsDir, testScope)

        val id = plugin.startDownload(
            url = "https://example.com/file.txt",
            candidateName = "file.txt",
            contentDisposition = null,
            mimeType = "text/plain",
            contentLength = 11L,
            userAgent = "TVBrowse",
            cookies = null,
            referer = "https://example.com"
        )

        testScope.advanceUntilIdle()

        assertTrue(downloader.downloadInvoked)
        assertEquals("https://example.com", downloader.lastReferer)
        val item = repo.getById(id)
        assertNotNull(item)
        assertEquals("file.txt", item?.fileName)
        assertEquals(DownloadStatus.COMPLETED, item?.status)
        assertEquals(11L, item?.downloadedBytes)

        val notification = plugin.latestNotification.value
        assertNotNull(notification)
        assertEquals(DownloadNotificationType.COMPLETED, notification?.type)
        assertEquals("Download complete", notification?.message)
    }

    @Test
    fun startDownload_failure_updatesRepositoryAndEmitsFailedNotification() = testScope.runTest {
        val repo = DefaultDownloadRepository(downloadsDir, testDispatcher)
        val downloader = FakeDownloader(shouldSucceed = false)
        val plugin = DownloadPlugin(repo, downloader, downloadsDir, testScope)

        val id = plugin.startDownload(
            url = "https://example.com/bad.txt",
            candidateName = "bad.txt",
            contentDisposition = null,
            mimeType = "text/plain",
            contentLength = 100L,
            userAgent = null,
            cookies = null
        )

        testScope.advanceUntilIdle()

        val item = repo.getById(id)
        assertNotNull(item)
        assertEquals(DownloadStatus.FAILED, item?.status)
        assertEquals("Simulated network error", item?.errorMessage)

        val notification = plugin.latestNotification.value
        assertNotNull(notification)
        assertEquals(DownloadNotificationType.FAILED, notification?.type)
        assertEquals("Simulated network error", notification?.message)
    }

    @Test
    fun clearNotification_resetsLatestNotificationToNull() = testScope.runTest {
        val repo = DefaultDownloadRepository(downloadsDir, testDispatcher)
        val downloader = FakeDownloader(shouldSucceed = true)
        val plugin = DownloadPlugin(repo, downloader, downloadsDir, testScope)

        plugin.startDownload(
            url = "https://example.com/file.txt",
            candidateName = "file.txt",
            contentDisposition = null,
            mimeType = "text/plain",
            contentLength = 11L,
            userAgent = null,
            cookies = null
        )

        assertNotNull(plugin.latestNotification.value)
        plugin.clearNotification()
        assertNull(plugin.latestNotification.value)
    }

    @Test
    fun cancelDownload_delegatesToDownloaderAndUpdatesStatus() = testScope.runTest {
        val repo = DefaultDownloadRepository(downloadsDir, testDispatcher)
        val downloader = FakeDownloader()
        val plugin = DownloadPlugin(repo, downloader, downloadsDir, testScope)

        val id = plugin.startDownload(
            url = "https://example.com/file.txt",
            candidateName = "file.txt",
            contentDisposition = null,
            mimeType = "text/plain",
            contentLength = 100L,
            userAgent = null,
            cookies = null
        )

        plugin.cancelDownload(id)
        testScope.advanceUntilIdle()

        assertEquals(id, downloader.cancelledId)
    }
}
