package com.sesbyte.sesnet.domain

import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Pure Kotlin utility for sanitizing filenames, formatting sizes, and classifying file types.
 *
 * Ensures zero path traversal vulnerabilities and zero android.* imports (Section 4.4).
 */
object DownloadSanitizer {

    private val ILLEGAL_CHARS = Regex("[\\\\/:*?\"<>|\\x00-\\x1F]")
    private val CONTENT_DISPOSITION_PATTERN = Regex(
        "(?:filename\\*=UTF-8''([^;\\r\\n]+)|filename=\"?([^\";\\r\\n]+)\"?)",
        RegexOption.IGNORE_CASE
    )

    /**
     * Extracts and sanitizes a safe filename from Content-Disposition, URL, and MIME type.
     */
    fun sanitizeFileName(
        contentDisposition: String?,
        url: String,
        mimeType: String?
    ): String {
        var rawName = extractFromContentDisposition(contentDisposition)

        if (rawName.isNullOrBlank()) {
            rawName = extractFromUrl(url)
        }

        if (rawName.isNullOrBlank()) {
            val ext = extensionForMimeType(mimeType)
            return "download_${System.currentTimeMillis()}$ext"
        }

        // Clean path traversal & invalid characters
        var cleaned = rawName
            .replace("\\", "/")
            .substringAfterLast('/')
            .replace(ILLEGAL_CHARS, "_")
            .trim()
            .trimStart('.')

        if (cleaned.isBlank() || cleaned == ".") {
            cleaned = "download_${System.currentTimeMillis()}"
        }

        // Truncate overly long names (max 100 chars, preserving extension)
        if (cleaned.length > 100) {
            val dotIndex = cleaned.lastIndexOf('.')
            cleaned = if (dotIndex in 1..90) {
                val ext = cleaned.substring(dotIndex)
                cleaned.substring(0, 100 - ext.length) + ext
            } else {
                cleaned.substring(0, 100)
            }
        }

        // If no extension, append based on MIME type
        if (!cleaned.contains('.')) {
            cleaned += extensionForMimeType(mimeType)
        }

        return cleaned
    }

    /**
     * Formats bytes into a human-readable string (e.g., 4.2 MB).
     */
    fun formatBytes(bytes: Long): String {
        if (bytes < 0) return "Unknown size"
        if (bytes < 1024) return "$bytes B"
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f GB", gb)
    }

    /**
     * Classifies a file for in-app viewing based on name and MIME type.
     */
    fun classifyFileType(fileName: String, mimeType: String?): ViewableFileType {
        val lowerMime = mimeType?.lowercase(Locale.US) ?: ""
        val lowerName = fileName.lowercase(Locale.US)

        return when {
            lowerMime == "text/html" || lowerMime == "application/xhtml+xml" || lowerName.matches(Regex(".*\\.(html|htm|xhtml)$")) ->
                ViewableFileType.HTML

            lowerMime.startsWith("image/") || lowerName.matches(Regex(".*\\.(png|jpg|jpeg|webp|gif|bmp|svg)$")) ->
                ViewableFileType.IMAGE

            lowerMime.startsWith("text/") || lowerName.matches(Regex(".*\\.(txt|json|csv|xml|log|md|kt|java|py|js|css)$")) ->
                ViewableFileType.TEXT

            lowerMime.startsWith("video/") || lowerMime.startsWith("audio/") || lowerName.matches(Regex(".*\\.(mp4|webm|mkv|mp3|wav|ogg|m4a|aac)$")) ->
                ViewableFileType.MEDIA

            else -> ViewableFileType.OTHER
        }
    }

    private fun extractFromContentDisposition(cd: String?): String? {
        if (cd.isNullOrBlank()) return null
        val match = CONTENT_DISPOSITION_PATTERN.find(cd) ?: return null
        val utf8Name = match.groups[1]?.value
        if (!utf8Name.isNullOrBlank()) {
            return try {
                URLDecoder.decode(utf8Name, StandardCharsets.UTF_8.name())
            } catch (_: Exception) {
                utf8Name
            }
        }
        val normalName = match.groups[2]?.value
        return normalName?.trim()
    }

    private fun extractFromUrl(url: String): String? {
        val path = url.substringBefore('?').substringBefore('#')
        val lastSegment = path.substringAfterLast('/')
        if (lastSegment.isBlank()) return null
        return try {
            URLDecoder.decode(lastSegment, StandardCharsets.UTF_8.name())
        } catch (_: Exception) {
            lastSegment
        }
    }

    private fun extensionForMimeType(mimeType: String?): String {
        return when (mimeType?.lowercase(Locale.US)?.trim()) {
            "image/png" -> ".png"
            "image/jpeg" -> ".jpg"
            "image/webp" -> ".webp"
            "image/gif" -> ".gif"
            "text/plain" -> ".txt"
            "text/html" -> ".html"
            "application/pdf" -> ".pdf"
            "application/json" -> ".json"
            "video/mp4" -> ".mp4"
            "audio/mpeg" -> ".mp3"
            "application/zip" -> ".zip"
            else -> ".bin"
        }
    }
}
