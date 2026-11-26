package com.sesbyte.sesnet.platform

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/**
 * Unit tests for [DefaultDownloader] testing streaming, progress, and error cleanup via ServerSocket.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class DefaultDownloaderTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private var serverSocket: ServerSocket? = null
    private var serverPort: Int = 0
    private var isRunning = true
    private var lastReceivedReferer: String? = null

    @Before
    fun setupServer() {
        isRunning = true
        serverSocket = ServerSocket(0).also { serverPort = it.localPort }

        thread {
            while (isRunning) {
                try {
                    val client: Socket = serverSocket?.accept() ?: break
                    thread { handleClient(client) }
                } catch (_: Exception) {
                    break
                }
            }
        }
    }

    private fun handleClient(socket: Socket) {
        try {
            socket.use { s ->
                val reader = BufferedReader(InputStreamReader(s.getInputStream()))
                val requestLine = reader.readLine() ?: return
                // Drain headers
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.startsWith("Referer: ", ignoreCase = true)) {
                        lastReceivedReferer = line.substring(9).trim()
                    }
                    if (line.isEmpty()) break
                }

                val out = s.getOutputStream()
                if (requestLine.contains("/sample.txt")) {
                    val body = "Hello, TVBrowse Download Manager!".toByteArray(Charsets.UTF_8)
                    val header = "HTTP/1.1 200 OK\r\nContent-Length: ${body.size}\r\nContent-Type: text/plain\r\nConnection: close\r\n\r\n"
                    out.write(header.toByteArray(Charsets.UTF_8))
                    out.write(body)
                    out.flush()
                } else if (requestLine.contains("/redirect")) {
                    val header = "HTTP/1.1 302 Found\r\nLocation: http://127.0.0.1:$serverPort/sample.txt\r\nConnection: close\r\n\r\n"
                    out.write(header.toByteArray(Charsets.UTF_8))
                    out.flush()
                } else {
                    val header = "HTTP/1.1 404 Not Found\r\nConnection: close\r\n\r\n"
                    out.write(header.toByteArray(Charsets.UTF_8))
                    out.flush()
                }
            }
        } catch (_: Exception) {}
    }

    @After
    fun tearDownServer() {
        isRunning = false
        try { serverSocket?.close() } catch (_: Exception) {}
    }

    @Test
    fun download_success_streamsFileAndReportsProgress() = runTest {
        val downloader = DefaultDownloader()
        val targetFile = File(tempFolder.root, "downloaded.txt")
        var reportedProgress = 0L
        var reportedTotal = 0L

        val result = downloader.download(
            url = "http://127.0.0.1:$serverPort/sample.txt",
            userAgent = "TVBrowse/1.0",
            cookies = null,
            targetFile = targetFile,
            onProgress = { current, total ->
                reportedProgress = current
                reportedTotal = total
            }
        )

        assertTrue(result.isSuccess)
        assertTrue(targetFile.exists())
        assertEquals("Hello, TVBrowse Download Manager!", targetFile.readText(Charsets.UTF_8))
        assertEquals(targetFile.length(), reportedProgress)
        assertEquals(targetFile.length(), reportedTotal)
    }

    @Test
    fun download_followsRedirect() = runTest {
        val downloader = DefaultDownloader()
        val targetFile = File(tempFolder.root, "redirected.txt")

        val result = downloader.download(
            url = "http://127.0.0.1:$serverPort/redirect",
            userAgent = "TVBrowse/1.0",
            cookies = null,
            targetFile = targetFile,
            onProgress = { _, _ -> }
        )

        assertTrue(result.isSuccess)
        assertTrue(targetFile.exists())
        assertEquals("Hello, TVBrowse Download Manager!", targetFile.readText(Charsets.UTF_8))
    }

    @Test
    fun download_withReferer_forwardsHeader() = runTest {
        val downloader = DefaultDownloader()
        val targetFile = File(tempFolder.root, "referer.txt")

        val result = downloader.download(
            url = "http://127.0.0.1:$serverPort/sample.txt",
            userAgent = "TVBrowse/1.0",
            cookies = null,
            targetFile = targetFile,
            referer = "https://example.com/source",
            onProgress = { _, _ -> }
        )

        assertTrue(result.isSuccess)
        assertEquals("https://example.com/source", lastReceivedReferer)
    }

    @Test
    fun download_dataUrl_decodesBase64AndWritesFile() = runTest {
        val downloader = DefaultDownloader()
        val targetFile = File(tempFolder.root, "data_file.txt")
        var reportedProgress = 0L

        // "SGVsbG8gRnJvbSBEYXRhIFVSTCE=" = "Hello From Data URL!"
        val dataUrl = "data:text/plain;base64,SGVsbG8gRnJvbSBEYXRhIFVSTCE="

        val result = downloader.download(
            url = dataUrl,
            userAgent = null,
            cookies = null,
            targetFile = targetFile,
            onProgress = { current, _ -> reportedProgress = current }
        )

        assertTrue(result.isSuccess)
        assertTrue(targetFile.exists())
        assertEquals("Hello From Data URL!", targetFile.readText(Charsets.UTF_8))
        assertEquals(20L, reportedProgress)
    }

    @Test
    fun download_error_cleansUpPartialFile() = runTest {
        val downloader = DefaultDownloader()
        val targetFile = File(tempFolder.root, "error.txt")

        val result = downloader.download(
            url = "http://127.0.0.1:$serverPort/nonexistent_404",
            userAgent = null,
            cookies = null,
            targetFile = targetFile,
            onProgress = { _, _ -> }
        )

        assertTrue(result.isFailure)
        assertFalse(targetFile.exists())
        assertFalse(File(tempFolder.root, "error.txt.part").exists())
    }
}
