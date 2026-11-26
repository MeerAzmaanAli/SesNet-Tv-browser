package com.sesbyte.sesnet.browser

import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Manages site storage, cookie expiration, cache clearing, and flush lifecycle (Section 4.5, FR-15, FR-16, HFR-08).
 * Strictly avoids UI dependencies (Section 4.4).
 */
class SiteDataManager(
    private val cookieManager: CookieManager = CookieManager.getInstance(),
    private val webStorage: WebStorage = WebStorage.getInstance()
) {

    /**
     * Flushes in-memory cookies to persistent disk storage (HFR-08).
     * Must be called on Activity onPause and onStop so logins survive sudden kills.
     */
    fun flushCookies() {
        cookieManager.flush()
    }

    /**
     * Clears local web storage and expires cookies for a specific origin across its domain hierarchy (FR-16, Section 4.5).
     * Note: WebView does not expose per-site HTTP disk cache clearing (documented in SP-4).
     */
    suspend fun clearSiteData(origin: String) = withContext(Dispatchers.IO) {
        // 1. Delete DOM WebStorage (localStorage, IndexedDB)
        webStorage.deleteOrigin(origin)

        // 2. Expire known cookies for this origin across domain hierarchy (Section 4.5)
        try {
            val cookieHeader = cookieManager.getCookie(origin) ?: return@withContext
            val cookieNames = CookieExpirationHelper.parseCookieNames(cookieHeader)
            val domainHierarchy = CookieExpirationHelper.resolveDomainHierarchy(origin)

            for (domain in domainHierarchy) {
                for (name in cookieNames) {
                    val expireHeaders = CookieExpirationHelper.buildExpirationHeaders(name, domain)
                    for (header in expireHeaders) {
                        cookieManager.setCookie(origin, header)
                    }
                }
            }
            cookieManager.flush()
        } catch (_: Exception) {
            // Best effort cookie cleanup
        }
    }

    /**
     * Clears global HTTP cache across all sites.
     */
    fun clearCache(webView: WebView) {
        webView.clearCache(true)
    }

    /**
     * Clears all cookies, DOM storage, cache, and form data across all origins (FR-16).
     */
    suspend fun clearAllData(webView: WebView? = null) = withContext(Dispatchers.IO) {
        webStorage.deleteAllData()
        withContext(Dispatchers.Main) {
            cookieManager.removeAllCookies(null)
            cookieManager.flush()
            webView?.clearCache(true)
            webView?.clearFormData()
        }
    }

    /**
     * Checks if a clear-on-exit cleanup is pending from a previous process exit (Section 4.5, FR-16).
     * If pending, executes clearAllData and acknowledges completion.
     */
    suspend fun executePendingClearIfNeeded(
        isPendingClear: suspend () -> Boolean,
        onClearCompleted: suspend () -> Unit,
        webView: WebView? = null
    ): Boolean {
        if (isPendingClear()) {
            clearAllData(webView)
            onClearCompleted()
            return true
        }
        return false
    }

    /**
     * Executes clear-on-exit flow (Section 4.5, FR-16).
     * Sets pendingClear before clearing; clears all data; then resets pendingClear.
     */
    suspend fun executeClearOnExit(
        setPendingClear: suspend (Boolean) -> Unit,
        webView: WebView? = null
    ) {
        setPendingClear(true)
        clearAllData(webView)
        setPendingClear(false)
    }
}
