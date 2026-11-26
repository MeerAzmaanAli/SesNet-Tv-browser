package com.sesbyte.sesnet.data

import com.sesbyte.sesnet.domain.DownloadItem
import com.sesbyte.sesnet.domain.DownloadStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * Unit tests for [DefaultDownloadRepository].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DefaultDownloadRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var downloadsDir: File
    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    @Before
    fun setup() {
        downloadsDir = tempFolder.newFolder("downloads")
    }

    @Test
    fun addAndGetDownload_persistsAndRetrieves() = testScope.runTest {
        val repo = DefaultDownloadRepository(downloadsDir, testDispatcher)
        val item = DownloadItem(
            id = "dl-1",
            url = "https://example.com/file.pdf",
            fileName = "file.pdf",
            filePath = File(downloadsDir, "file.pdf").absolutePath,
            mimeType = "application/pdf",
            totalBytes = 1024L,
            downloadedBytes = 1024L,
            status = DownloadStatus.COMPLETED,
            timestamp = 1000L
        )

        repo.addOrUpdate(item)

        val retrieved = repo.getById("dl-1")
        assertNotNull(retrieved)
        assertEquals("file.pdf", retrieved?.fileName)
        assertEquals(DownloadStatus.COMPLETED, retrieved?.status)
    }

    @Test
    fun deleteDownload_removesItemAndFile() = testScope.runTest {
        val physicalFile = File(downloadsDir, "image.png")
        physicalFile.writeText("sample data")
        assertTrue(physicalFile.exists())

        val repo = DefaultDownloadRepository(downloadsDir, testDispatcher)
        val item = DownloadItem(
            id = "dl-2",
            url = "https://example.com/image.png",
            fileName = "image.png",
            filePath = physicalFile.absolutePath,
            mimeType = "image/png",
            totalBytes = 11L,
            downloadedBytes = 11L,
            status = DownloadStatus.COMPLETED,
            timestamp = 2000L
        )
        repo.addOrUpdate(item)

        val deleted = repo.delete("dl-2")
        assertTrue(deleted)
        assertNull(repo.getById("dl-2"))
        assertFalse(physicalFile.exists())
    }

    @Test
    fun reloadRepository_restoresFromDisk() = testScope.runTest {
        val repo1 = DefaultDownloadRepository(downloadsDir, testDispatcher)
        val item = DownloadItem(
            id = "dl-3",
            url = "https://example.com/doc.txt",
            fileName = "doc.txt",
            filePath = File(downloadsDir, "doc.txt").absolutePath,
            mimeType = "text/plain",
            totalBytes = 50L,
            downloadedBytes = 50L,
            status = DownloadStatus.COMPLETED,
            timestamp = 3000L
        )
        repo1.addOrUpdate(item)

        // Create second instance reading same directory
        val repo2 = DefaultDownloadRepository(downloadsDir, testDispatcher)
        val retrieved = repo2.getById("dl-3")
        assertNotNull(retrieved)
        assertEquals("doc.txt", retrieved?.fileName)
    }
}
