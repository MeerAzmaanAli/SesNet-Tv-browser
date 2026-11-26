package com.sesbyte.sesnet.platform

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Android implementation of [AppLauncher] using [android.content.pm.PackageManager] (FR-24, D-017, Section 4.5).
 */
class DefaultAppLauncher(
    private val context: Context
) : AppLauncher {

    companion object {
        val NETFLIX_PACKAGES = listOf("com.netflix.ninja", "com.netflix.mediaclient")
        val YOUTUBE_PACKAGES = listOf("com.google.android.youtube.tv", "com.google.android.youtube")
    }

    override fun getNativeAppForUrl(url: String): NativeAppInfo? {
        val pm = context.packageManager
        return when (NativeAppClassifier.classify(url)) {
            NativeAppClassifier.TargetService.NETFLIX -> {
                val pkg = NETFLIX_PACKAGES.firstOrNull { isPackageInstalled(pm, it) }
                pkg?.let { NativeAppInfo(it, "Netflix", isMandatoryHandoff = true) }
            }
            NativeAppClassifier.TargetService.YOUTUBE -> {
                val pkg = YOUTUBE_PACKAGES.firstOrNull { isPackageInstalled(pm, it) }
                pkg?.let { NativeAppInfo(it, "YouTube", isMandatoryHandoff = false) }
            }
            NativeAppClassifier.TargetService.NONE -> null
        }
    }

    override fun launchApp(packageName: String, url: String?): Boolean {
        val pm = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(packageName)
            ?: pm.getLaunchIntentForPackage(packageName)
            ?: return false

        if (!url.isNullOrBlank()) {
            intent.data = Uri.parse(url)
            intent.action = Intent.ACTION_VIEW
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return try {
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun isPackageInstalled(pm: android.content.pm.PackageManager, packageName: String): Boolean {
        return try {
            pm.getPackageInfo(packageName, 0)
            true
        } catch (_: Exception) {
            false
        }
    }
}
