package com.sesbyte.sesnet.platform

/**
 * Platform abstraction for detecting and launching native TV applications (FR-24, D-017, Section 4.5).
 */
interface AppLauncher {

    /**
     * Finds installed native TV app matching the target URL.
     *
     * @param url Target web page URL.
     * @return [NativeAppInfo] if installed native app exists, null otherwise.
     */
    fun getNativeAppForUrl(url: String): NativeAppInfo?

    /**
     * Launches the native application.
     *
     * @param packageName Android package name to launch.
     * @param url Optional deep-link or web URL to pass to the intent.
     * @return True if launch intent was successfully dispatched.
     */
    fun launchApp(packageName: String, url: String? = null): Boolean
}
