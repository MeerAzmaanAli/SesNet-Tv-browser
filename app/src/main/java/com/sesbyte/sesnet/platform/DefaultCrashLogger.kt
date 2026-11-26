package com.sesbyte.sesnet.platform

import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Default [CrashLogger] writing fatal crashes to a compact local log file (HFR-36).
 */
class DefaultCrashLogger(
    private val crashLogFile: File,
    private val appVersion: String = "1.0.0"
) : CrashLogger {

    private var defaultHandler: Thread.UncaughtExceptionHandler? = null

    override fun init() {
        defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            logCrash(thread, throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    override fun getPendingCrashSummary(): String? {
        return try {
            if (crashLogFile.exists() && crashLogFile.length() > 0) {
                crashLogFile.readText()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    override fun clearPendingCrash() {
        try {
            if (crashLogFile.exists()) {
                crashLogFile.delete()
            }
        } catch (_: Exception) {
            // Ignore deletion errors
        }
    }

    internal fun logCrash(thread: Thread, throwable: Throwable) {
        try {
            val parent = crashLogFile.parentFile
            if (parent != null && !parent.exists()) {
                parent.mkdirs()
            }

            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            val stackTrace = sw.toString().take(1500) // Compact limit

            val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            val summary = buildString {
                appendLine("TVBrowse Crash Report")
                appendLine("Time: $timestamp")
                appendLine("Version: $appVersion")
                appendLine("Thread: ${thread.name}")
                appendLine("Exception: ${throwable.javaClass.simpleName}: ${throwable.message}")
                appendLine("--- Stack Trace ---")
                appendLine(stackTrace)
            }

            crashLogFile.writeText(summary)
        } catch (_: Exception) {
            // Never throw during uncaught exception handler
        }
    }
}
