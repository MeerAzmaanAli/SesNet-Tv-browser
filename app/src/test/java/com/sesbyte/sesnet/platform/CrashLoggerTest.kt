package com.sesbyte.sesnet.platform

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
 * Unit tests for CrashLogger (HFR-36).
 */
class CrashLoggerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var crashFile: File
    private lateinit var logger: DefaultCrashLogger

    @Before
    fun setUp() {
        crashFile = File(tempFolder.root, "crash.log")
        logger = DefaultCrashLogger(crashLogFile = crashFile, appVersion = "1.0.0")
    }

    @Test
    fun noCrash_returnsNull() {
        assertNull(logger.getPendingCrashSummary())
    }

    @Test
    fun logCrash_writesSummaryReadableOnNextLaunch() {
        val simulatedException = NullPointerException("Simulated test crash")
        logger.logCrash(Thread.currentThread(), simulatedException)

        val summary = logger.getPendingCrashSummary()
        assertNotNull(summary)
        assertTrue(summary!!.contains("TVBrowse Crash Report"))
        assertTrue(summary.contains("NullPointerException"))
        assertTrue(summary.contains("Simulated test crash"))
    }

    @Test
    fun clearPendingCrash_deletesCrashFile() {
        logger.logCrash(Thread.currentThread(), RuntimeException("Test"))
        assertNotNull(logger.getPendingCrashSummary())

        logger.clearPendingCrash()
        assertNull(logger.getPendingCrashSummary())
        assertNull(logger.getPendingCrashSummary())
    }
}
