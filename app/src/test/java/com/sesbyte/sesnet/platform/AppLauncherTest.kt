package com.sesbyte.sesnet.platform

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [AppLauncher] interface and contract (FR-24, D-017).
 */
class AppLauncherTest {

    private class FakeAppLauncher(
        private val installedPackages: Set<String>
    ) : AppLauncher {
        var lastLaunchedPackage: String? = null
        var lastLaunchedUrl: String? = null

        override fun getNativeAppForUrl(url: String): NativeAppInfo? {
            return when (NativeAppClassifier.classify(url)) {
                NativeAppClassifier.TargetService.NETFLIX -> {
                    val pkg = listOf("com.netflix.ninja", "com.netflix.mediaclient")
                        .firstOrNull { installedPackages.contains(it) }
                    pkg?.let { NativeAppInfo(it, "Netflix", isMandatoryHandoff = true) }
                }
                NativeAppClassifier.TargetService.YOUTUBE -> {
                    val pkg = listOf("com.google.android.youtube.tv", "com.google.android.youtube")
                        .firstOrNull { installedPackages.contains(it) }
                    pkg?.let { NativeAppInfo(it, "YouTube", isMandatoryHandoff = false) }
                }
                NativeAppClassifier.TargetService.NONE -> null
            }
        }

        override fun launchApp(packageName: String, url: String?): Boolean {
            lastLaunchedPackage = packageName
            lastLaunchedUrl = url
            return installedPackages.contains(packageName)
        }
    }

    @Test
    fun getNativeAppForUrl_whenNetflixInstalled_returnsMandatoryHandoff() {
        val launcher = FakeAppLauncher(setOf("com.netflix.ninja"))
        val info = launcher.getNativeAppForUrl("https://www.netflix.com/browse")

        assertNotNull(info)
        assertEquals("com.netflix.ninja", info?.packageName)
        assertEquals("Netflix", info?.appName)
        assertTrue(info?.isMandatoryHandoff == true)
    }

    @Test
    fun getNativeAppForUrl_whenNetflixNotInstalled_returnsNull() {
        val launcher = FakeAppLauncher(emptySet())
        val info = launcher.getNativeAppForUrl("https://www.netflix.com/browse")

        assertNull(info)
    }

    @Test
    fun getNativeAppForUrl_whenYouTubeTvInstalled_returnsOptionalHandoff() {
        val launcher = FakeAppLauncher(setOf("com.google.android.youtube.tv"))
        val info = launcher.getNativeAppForUrl("https://www.youtube.com")

        assertNotNull(info)
        assertEquals("com.google.android.youtube.tv", info?.packageName)
        assertEquals("YouTube", info?.appName)
        assertFalse(info?.isMandatoryHandoff == true)
    }

    @Test
    fun launchApp_recordsPackageAndUrl() {
        val launcher = FakeAppLauncher(setOf("com.netflix.ninja"))
        val success = launcher.launchApp("com.netflix.ninja", "https://netflix.com")

        assertTrue(success)
        assertEquals("com.netflix.ninja", launcher.lastLaunchedPackage)
        assertEquals("https://netflix.com", launcher.lastLaunchedUrl)
    }
}
