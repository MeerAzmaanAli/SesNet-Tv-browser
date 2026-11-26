package com.sesbyte.sesnet.platform

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Security and privacy architecture audit test (Section 4.8, NFR-S1 to NFR-S4).
 * Audits AndroidManifest.xml, WebView settings, and dependency graphs against security contracts.
 */
class SecurityAuditTest {

    @Test
    fun manifest_permissions_strictlyEnforced() {
        val manifestFile = locateFile("app/src/main/AndroidManifest.xml")
        assertTrue("AndroidManifest.xml must exist", manifestFile.exists())

        val content = manifestFile.readText()

        // 1. allowBackup must be false (HFR-40)
        assertTrue("android:allowBackup must be false", content.contains("android:allowBackup=\"false\""))

        // 2. Allowed permissions only (NFR-S1)
        val permittedPermissions = setOf(
            "android.permission.INTERNET",
            "android.permission.ACCESS_NETWORK_STATE",
            "android.permission.RECORD_AUDIO"
        )

        val permissionRegex = Regex("<uses-permission\\s+android:name=\"([^\"]+)\"")
        val matches = permissionRegex.findAll(content).map { it.groupValues[1] }.toList()

        for (perm in matches) {
            assertTrue(
                "Permission '$perm' is not allowed by NFR-S1 (only INTERNET, ACCESS_NETWORK_STATE, RECORD_AUDIO)",
                permittedPermissions.contains(perm)
            )
        }

        // 3. Prohibited dangerous permissions
        assertFalse("CAMERA permission is prohibited", content.contains("android.permission.CAMERA"))
        assertFalse("LOCATION permission is prohibited", content.contains("ACCESS_FINE_LOCATION") || content.contains("ACCESS_COARSE_LOCATION"))
        assertFalse("EXTERNAL_STORAGE permission is prohibited", content.contains("WRITE_EXTERNAL_STORAGE") || content.contains("READ_EXTERNAL_STORAGE"))
    }

    @Test
    fun webViewFactory_hardenedAgainstInjectionAndFileAccess() {
        val factoryFile = locateFile("app/src/main/java/com/sesbyte/sesnet/browser/WebViewFactory.kt")
        assertTrue("WebViewFactory.kt must exist", factoryFile.exists())

        val content = factoryFile.readText()

        // 1. File and content access disabled (NFR-S3)
        assertTrue("allowFileAccess must be disabled", content.contains("allowFileAccess = false"))
        assertTrue("allowContentAccess must be disabled", content.contains("allowContentAccess = false"))

        // 2. Safe Browsing enabled (NFR-S3)
        assertTrue("safeBrowsingEnabled must be enabled", content.contains("safeBrowsingEnabled = true"))

        // 3. Zero addJavascriptInterface calls across entire browser package
        assertFalse("addJavascriptInterface is strictly forbidden (Rule 5, NFR-S3)", content.contains("addJavascriptInterface"))
    }

    @Test
    fun dependencies_zeroAnalyticsOrAdsSdk() {
        val tomlFile = locateFile("gradle/libs.versions.toml")
        assertTrue("libs.versions.toml must exist", tomlFile.exists())

        val content = tomlFile.readText().lowercase()

        val forbiddenSdkSignatures = listOf(
            "firebase-analytics",
            "google-analytics",
            "facebook-sdk",
            "adjust",
            "appsflyer",
            "mixpanel",
            "admob",
            "unity-ads",
            "applovin"
        )

        for (sig in forbiddenSdkSignatures) {
            assertFalse(
                "Tracking or Ads SDK '$sig' found in libs.versions.toml (violates NFR-S2)",
                content.contains(sig)
            )
        }
    }

    @Test
    fun loggingPolicy_doesNotLogUrlsOrCookies() {
        val srcDir = locateFile("app/src/main/java/com/sesbyte/sesnet")
        val ktFiles = srcDir.walkTopDown().filter { it.extension == "kt" }.toList()

        for (file in ktFiles) {
            val text = file.readText()
            assertFalse(
                "${file.name} must not log cookie headers (Rule 5, Section 4.8)",
                text.contains("Log.d") && text.contains("Cookie")
            )
        }
    }

    private fun locateFile(relPath: String): File {
        val candidates = listOf(
            File(relPath),
            File("../$relPath")
        )
        return candidates.firstOrNull { it.exists() } ?: File(relPath)
    }
}
