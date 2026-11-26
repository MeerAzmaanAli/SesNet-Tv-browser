package com.sesbyte.sesnet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DownloadNotificationTest {

    @Test
    fun createNotification_propertiesRetained() {
        val item = DownloadItem(
            id = "dl-1",
            url = "https://example.com/file.zip",
            fileName = "file.zip",
            filePath = "/downloads/file.zip",
            mimeType = "application/zip",
            totalBytes = 2048L,
            downloadedBytes = 2048L,
            status = DownloadStatus.COMPLETED,
            timestamp = 1000L
        )

        val notification = DownloadNotification(
            id = "dl-1",
            fileName = "file.zip",
            type = DownloadNotificationType.COMPLETED,
            message = "Download complete",
            item = item,
            timestamp = 1000L
        )

        assertEquals("dl-1", notification.id)
        assertEquals("file.zip", notification.fileName)
        assertEquals(DownloadNotificationType.COMPLETED, notification.type)
        assertEquals("Download complete", notification.message)
        assertNotNull(notification.item)
        assertEquals(2048L, notification.item?.downloadedBytes)
    }

    @Test
    fun createNotification_withoutItem_hasNullItem() {
        val notification = DownloadNotification(
            id = "dl-2",
            fileName = "bad.txt",
            type = DownloadNotificationType.FAILED,
            message = "Server returned 404"
        )

        assertEquals(DownloadNotificationType.FAILED, notification.type)
        assertEquals("Server returned 404", notification.message)
        assertNull(notification.item)
    }
}
