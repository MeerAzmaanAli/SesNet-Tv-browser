package com.sesbyte.sesnet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [DownloadSanitizer] (FR-DL-1, FR-DL-4).
 */
class DownloadSanitizerTest {

    @Test
    fun sanitizeFileName_parsesStandardContentDisposition() {
        val name = DownloadSanitizer.sanitizeFileName(
            contentDisposition = "attachment; filename=\"report.pdf\"",
            url = "https://example.com/download",
            mimeType = "application/pdf"
        )
        assertEquals("report.pdf", name)
    }

    @Test
    fun sanitizeFileName_parsesUtf8ContentDisposition() {
        val name = DownloadSanitizer.sanitizeFileName(
            contentDisposition = "attachment; filename*=UTF-8''my%20document.pdf",
            url = "https://example.com/download",
            mimeType = "application/pdf"
        )
        assertEquals("my document.pdf", name)
    }

    @Test
    fun sanitizeFileName_stripsPathTraversal() {
        val name = DownloadSanitizer.sanitizeFileName(
            contentDisposition = "attachment; filename=\"../../../../etc/passwd\"",
            url = "https://example.com/download",
            mimeType = "text/plain"
        )
        assertFalse(name.contains(".."))
        assertFalse(name.contains("/"))
        assertEquals("passwd.txt", name)
    }

    @Test
    fun sanitizeFileName_stripsIllegalCharacters() {
        val name = DownloadSanitizer.sanitizeFileName(
            contentDisposition = "attachment; filename=\"test:file*name?.png\"",
            url = "https://example.com/download",
            mimeType = "image/png"
        )
        assertFalse(name.contains(":"))
        assertFalse(name.contains("*"))
        assertFalse(name.contains("?"))
        assertEquals("test_file_name_.png", name)
    }

    @Test
    fun sanitizeFileName_fallsBackToUrl() {
        val name = DownloadSanitizer.sanitizeFileName(
            contentDisposition = null,
            url = "https://example.com/files/archive_2026.zip?token=123",
            mimeType = "application/zip"
        )
        assertEquals("archive_2026.zip", name)
    }

    @Test
    fun sanitizeFileName_appendsExtensionWhenMissing() {
        val name = DownloadSanitizer.sanitizeFileName(
            contentDisposition = "attachment; filename=\"avatar\"",
            url = "https://example.com/avatar",
            mimeType = "image/png"
        )
        assertEquals("avatar.png", name)
    }

    @Test
    fun formatBytes_formatsCorrectly() {
        assertEquals("Unknown size", DownloadSanitizer.formatBytes(-1))
        assertEquals("500 B", DownloadSanitizer.formatBytes(500))
        assertEquals("1.5 KB", DownloadSanitizer.formatBytes(1536))
        assertEquals("4.2 MB", DownloadSanitizer.formatBytes(4404019))
        assertEquals("1.25 GB", DownloadSanitizer.formatBytes(1342177280))
    }

    @Test
    fun classifyFileType_categorizesAppropriately() {
        assertEquals(ViewableFileType.IMAGE, DownloadSanitizer.classifyFileType("photo.jpg", "image/jpeg"))
        assertEquals(ViewableFileType.IMAGE, DownloadSanitizer.classifyFileType("vector.svg", null))
        assertEquals(ViewableFileType.TEXT, DownloadSanitizer.classifyFileType("notes.txt", "text/plain"))
        assertEquals(ViewableFileType.TEXT, DownloadSanitizer.classifyFileType("config.json", null))
        assertEquals(ViewableFileType.HTML, DownloadSanitizer.classifyFileType("index.html", "text/html"))
        assertEquals(ViewableFileType.MEDIA, DownloadSanitizer.classifyFileType("video.mp4", "video/mp4"))
        assertEquals(ViewableFileType.OTHER, DownloadSanitizer.classifyFileType("app.apk", "application/vnd.android.package-archive"))
    }
}
