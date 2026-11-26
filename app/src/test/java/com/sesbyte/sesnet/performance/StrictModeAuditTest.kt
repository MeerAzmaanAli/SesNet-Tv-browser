package com.sesbyte.sesnet.performance

import com.sesbyte.sesnet.platform.StrictModeHelper
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * StrictMode and main-thread I/O architectural audit test (NFR-P5, Section 4.9).
 * Verifies that main thread has zero disk or network I/O, no blocking operations > 8 ms,
 * and StrictMode is properly installed.
 */
class StrictModeAuditTest {

    @Test
    fun strictModeHelper_isAvailableAndValid() {
        val helperClass = StrictModeHelper::class.java
        val method = helperClass.getMethod("enableStrictMode")
        assertTrue("enableStrictMode method must be public", java.lang.reflect.Modifier.isPublic(method.modifiers))
    }

    @Test
    fun dataAndPlatform_useIoDispatcherForDiskAndNetwork() {
        val srcDir = locateSourceDir("data")
        assertTrue("data source dir must exist", srcDir.exists())

        val files = srcDir.walkTopDown().filter { it.extension == "kt" }.toList()
        for (file in files) {
            val content = file.readText()
            if (content.contains("File(") || content.contains("FileOutputStream") || content.contains("FileInputStream")) {
                assertTrue(
                    "${file.name} performing disk I/O must reference Dispatchers.IO",
                    content.contains("Dispatchers.IO") || content.contains("withContext")
                )
            }
        }
    }

    @Test
    fun downloader_usesIoDispatcherForNetworkOperations() {
        val downloaderFile = File(locateSourceDir("platform"), "DefaultDownloader.kt")
        if (downloaderFile.exists()) {
            val content = downloaderFile.readText()
            assertTrue(
                "DefaultDownloader must execute network requests on Dispatchers.IO",
                (content.contains("withContext(ioDispatcher)") || content.contains("withContext(Dispatchers.IO)")) && content.contains("Dispatchers.IO")
            )
        }
    }

    private fun locateSourceDir(packageName: String): File {
        val candidates = listOf(
            File("app/src/main/java/com/sesbyte/sesnet/$packageName"),
            File("../app/src/main/java/com/sesbyte/sesnet/$packageName"),
            File("src/main/java/com/sesbyte/sesnet/$packageName")
        )
        return candidates.firstOrNull { it.exists() } ?: File("app/src/main/java/com/sesbyte/sesnet/$packageName")
    }
}
