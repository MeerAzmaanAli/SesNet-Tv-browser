package com.sesbyte.sesnet.platform

import android.os.StrictMode

/**
 * StrictMode configuration helper (NFR-P5, Section 4.9).
 * Enforces zero disk or network I/O on the main thread and detects object/activity leaks.
 */
object StrictModeHelper {

    fun enableStrictMode() {
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectDiskReads()
                .detectDiskWrites()
                .detectNetwork()
                .detectCustomSlowCalls()
                .penaltyLog()
                .build()
        )

        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectLeakedSqlLiteObjects()
                .detectLeakedClosableObjects()
                .detectActivityLeaks()
                .penaltyLog()
                .build()
        )
    }
}
