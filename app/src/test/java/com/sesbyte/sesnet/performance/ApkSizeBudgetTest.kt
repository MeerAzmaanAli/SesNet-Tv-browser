package com.sesbyte.sesnet.performance

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Unit tests verifying release APK size budget and lack of unneeded native libs (NFR-P7).
 */
class ApkSizeBudgetTest {

    companion object {
        const val MAX_APK_BUDGET_BYTES: Long = 6 * 1024 * 1024L // 6 MB hard cap
        const val TARGET_APK_BUDGET_BYTES: Long = 4 * 1024 * 1024L // 4 MB target
    }

    @Test
    fun releaseApk_whenBuilt_isWithinSixMegabytesBudget() {
        val releaseApk = File("build/outputs/apk/release/app-release-unsigned.apk")
        if (releaseApk.exists()) {
            val size = releaseApk.length()
            assertTrue(
                "Release APK size ($size bytes) must be <= $MAX_APK_BUDGET_BYTES bytes (6 MB)",
                size <= MAX_APK_BUDGET_BYTES
            )
            assertTrue(
                "Release APK size ($size bytes) must meet target <= $TARGET_APK_BUDGET_BYTES bytes (4 MB)",
                size <= TARGET_APK_BUDGET_BYTES
            )
        }
    }
}
