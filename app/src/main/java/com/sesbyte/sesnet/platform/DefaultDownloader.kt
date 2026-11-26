package com.sesbyte.sesnet.platform

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.coroutineContext

/**
 * Standard HTTP & data-URI downloader using [HttpURLConnection] with zero external libraries.
 *
 * Runs purely on [ioDispatcher] and releases all connections and buffers upon completion.
 */
class DefaultDownloader(
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val progressThrottleMs: Long = 250L
) : Downloader {

    private val activeConnections = ConcurrentHashMap<String, HttpURLConnection>()

    override suspend fun download(
        url: String,
        userAgent: String?,
        cookies: String?,
        targetFile: File,
        referer: String?,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<Unit> = withContext(ioDispatcher) {
        if (url.startsWith("data:", ignoreCase = true)) {
            return@withContext downloadDataUrl(url, targetFile, onProgress)
        }

        var connection: HttpURLConnection? = null
        var inputStream: InputStream? = null
        var outputStream: FileOutputStream? = null
        targetFile.parentFile?.mkdirs()
        val tempFile = File(targetFile.parentFile, "${targetFile.name}.part")

        try {
            var currentUrl = url
            var redirects = 0
            val maxRedirects = 5
            var activeCookies = cookies

            while (redirects < maxRedirects) {
                val parsedUrl = URL(currentUrl)
                val conn = (parsedUrl.openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 30000
                    instanceFollowRedirects = false
                    setRequestProperty("User-Agent", userAgent ?: "Mozilla/5.0 (Linux; Android 10; TV)")
                    setRequestProperty("Accept", "*/*")
                    if (!activeCookies.isNullOrBlank()) {
                        setRequestProperty("Cookie", activeCookies)
                    }
                    if (!referer.isNullOrBlank()) {
                        setRequestProperty("Referer", referer)
                    }
                }
                connection = conn

                val responseCode = conn.responseCode
                if (responseCode in 300..399) {
                    val location = conn.getHeaderField("Location")
                    val setCookie = conn.getHeaderField("Set-Cookie")
                    if (!setCookie.isNullOrBlank()) {
                        activeCookies = if (activeCookies.isNullOrBlank()) setCookie else "$activeCookies; $setCookie"
                    }
                    conn.disconnect()
                    if (!location.isNullOrBlank()) {
                        val cleanLoc = location.trim()
                        currentUrl = if (cleanLoc.startsWith("http://") || cleanLoc.startsWith("https://")) {
                            cleanLoc
                        } else {
                            URL(parsedUrl, cleanLoc).toString()
                        }
                        redirects++
                        continue
                    }
                }

                if (responseCode !in 200..299) {
                    throw IllegalStateException("HTTP error $responseCode: ${conn.responseMessage}")
                }
                break
            }

            val conn = connection ?: throw IllegalStateException("Failed to open connection")
            val totalBytes = conn.contentLengthLong

            inputStream = conn.inputStream
            outputStream = FileOutputStream(tempFile)

            val buffer = ByteArray(8192)
            var bytesRead = 0
            var totalRead = 0L
            var lastProgressTime = 0L

            while (coroutineContext.isActive && inputStream.read(buffer).also { bytesRead = it } != -1) {
                outputStream.write(buffer, 0, bytesRead)
                totalRead += bytesRead

                val now = System.currentTimeMillis()
                if (now - lastProgressTime >= progressThrottleMs || totalRead == totalBytes) {
                    lastProgressTime = now
                    onProgress(totalRead, totalBytes)
                }
            }

            if (!coroutineContext.isActive) {
                throw InterruptedException("Download cancelled by user")
            }

            outputStream.flush()
            outputStream.close()
            outputStream = null

            if (targetFile.exists()) {
                targetFile.delete()
            }
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            if (!targetFile.exists() || targetFile.length() == 0L) {
                throw IllegalStateException("Downloaded file is empty or could not be saved to disk")
            }

            onProgress(totalRead, totalBytes)
            Result.success(Unit)
        } catch (e: Exception) {
            tempFile.delete()
            Result.failure(e)
        } finally {
            try { outputStream?.close() } catch (_: Exception) {}
            try { inputStream?.close() } catch (_: Exception) {}
            try { connection?.disconnect() } catch (_: Exception) {}
        }
    }

    private fun downloadDataUrl(
        dataUrl: String,
        targetFile: File,
        onProgress: (Long, Long) -> Unit
    ): Result<Unit> {
        return try {
            targetFile.parentFile?.mkdirs()
            val commaIdx = dataUrl.indexOf(',')
            if (commaIdx == -1) {
                return Result.failure(IllegalArgumentException("Invalid data URL"))
            }
            val meta = dataUrl.substring(5, commaIdx)
            val rawData = dataUrl.substring(commaIdx + 1)
            val bytes = if (meta.contains(";base64", ignoreCase = true)) {
                decodeBase64(rawData)
            } else {
                URLDecoder.decode(rawData, "UTF-8").toByteArray(Charsets.UTF_8)
            }
            targetFile.writeBytes(bytes)
            onProgress(bytes.size.toLong(), bytes.size.toLong())
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun decodeBase64(input: String): ByteArray {
        val clean = input.filterNot { it.isWhitespace() }
        val table = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
        val output = ByteArrayOutputStream()
        var buffer = 0
        var bits = 0
        for (ch in clean) {
            if (ch == '=') break
            val idx = table.indexOf(ch)
            if (idx >= 0) {
                buffer = (buffer shl 6) or idx
                bits += 6
                if (bits >= 8) {
                    bits -= 8
                    output.write((buffer shr bits) and 0xFF)
                }
            }
        }
        return output.toByteArray()
    }

    override fun cancel(downloadId: String) {
        activeConnections.remove(downloadId)?.disconnect()
    }
}
