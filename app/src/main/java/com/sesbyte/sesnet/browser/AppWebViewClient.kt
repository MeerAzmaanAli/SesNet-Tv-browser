package com.sesbyte.sesnet.browser

import android.graphics.Bitmap
import android.net.http.SslError
import android.os.Build
import android.webkit.HttpAuthHandler
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient

/**
 * Custom [WebViewClient] enforcing URL navigation policy and error handling (HFR-21, Section 4.5, Section 4.7).
 *
 * NOTE: shouldInterceptRequest is deliberately NOT overridden in v1 per Rule 5 and Section 4.5.
 */
class AppWebViewClient(
    private val browserController: BrowserController? = null,
    private val onInternalAction: (InternalAction) -> Unit = {},
    private val onBlockedUrl: (url: String, reason: String) -> Unit = { _, _ -> },
    private val onUnsupportedScheme: (scheme: String, message: String) -> Unit = { _, _ -> },
    private val onErrorPageRequired: (errorDescription: String, failingUrl: String) -> Unit = { _, _ -> },
    private val onSslErrorOccurred: (error: SslError, failingUrl: String) -> Unit = { _, _ -> },
    private val onRendererCrashed: (didCrash: Boolean) -> Unit = {},
    private val onHttpAuthRequested: ((host: String, realm: String, handler: HttpAuthHandler) -> Unit)? = null
) : WebViewClient() {

    private var pendingSslHandler: SslErrorHandler? = null
    private var pendingSslHost: String? = null
    private var pendingSslUrl: String? = null
    private val allowedSslHosts = mutableSetOf<String>()

    fun proceedSsl(): String? {
        val target = pendingSslUrl
        pendingSslHost?.let { allowedSslHosts.add(it) }
        val handler = pendingSslHandler
        pendingSslHandler = null
        pendingSslHost = null
        pendingSslUrl = null
        handler?.proceed()
        return target
    }

    fun cancelSsl() {
        val handler = pendingSslHandler
        pendingSslHandler = null
        pendingSslHost = null
        pendingSslUrl = null
        handler?.cancel()
    }

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        val url = request?.url?.toString() ?: return false
        return handleUrlNavigation(url)
    }

    @Deprecated("Deprecated in Java")
    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
        val targetUrl = url ?: return false
        return handleUrlNavigation(targetUrl)
    }

    private fun handleUrlNavigation(url: String): Boolean {
        return when (val result = UrlPolicy.evaluate(url)) {
            is UrlPolicyResult.Allow -> false
            is UrlPolicyResult.Internal -> {
                onInternalAction(result.action)
                true
            }
            is UrlPolicyResult.Block -> {
                onBlockedUrl(url, result.reason)
                true
            }
            is UrlPolicyResult.Unsupported -> {
                onUnsupportedScheme(result.scheme, result.message)
                true
            }
        }
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        super.onPageStarted(view, url, favicon)
        if (url != null) {
            browserController?.onPageStarted(url)
        }
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        if (url != null) {
            browserController?.onPageFinished(url)
        }
    }

    override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
        super.doUpdateVisitedHistory(view, url, isReload)
        if (url != null) {
            browserController?.onPageStarted(url)
        }
    }

    override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?
    ) {
        super.onReceivedError(view, request, error)
        if (request?.isForMainFrame == true) {
            val description = error?.description?.toString() ?: "Unknown loading error"
            val failingUrl = request.url?.toString() ?: ""
            browserController?.onReceivedError(description)
            onErrorPageRequired(description, failingUrl)
        }
    }

    override fun onReceivedSslError(
        view: WebView?,
        handler: SslErrorHandler?,
        error: SslError?
    ) {
        val failingUrl = error?.url ?: ""
        val host = try { android.net.Uri.parse(failingUrl).host ?: "" } catch (_: Exception) { "" }
        if (host.isNotEmpty() && allowedSslHosts.contains(host)) {
            handler?.proceed()
            return
        }

        val currentUrl = view?.url
        val isMainFrame = currentUrl.isNullOrBlank() ||
            currentUrl == "about:blank" ||
            currentUrl == failingUrl ||
            try { android.net.Uri.parse(currentUrl).host == host } catch (_: Exception) { false }

        if (!isMainFrame) {
            // Cancel subresource request silently without interrupting page navigation
            handler?.cancel()
            return
        }

        pendingSslHandler = handler
        pendingSslHost = host
        pendingSslUrl = failingUrl
        browserController?.onReceivedError("SSL Security Error: $failingUrl")
        if (error != null) {
            onSslErrorOccurred(error, failingUrl)
        }
    }

    override fun onReceivedHttpAuthRequest(
        view: WebView?,
        handler: HttpAuthHandler?,
        host: String?,
        realm: String?
    ) {
        if (onHttpAuthRequested != null && handler != null) {
            onHttpAuthRequested.invoke(host ?: "", realm ?: "", handler)
        } else {
            handler?.cancel()
        }
    }

    override fun onRenderProcessGone(
        view: WebView?,
        detail: RenderProcessGoneDetail?
    ): Boolean {
        // Prevent application crash; notify recovery handler (HFR-03)
        val didCrash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            detail?.didCrash() ?: false
        } else {
            false
        }
        onRendererCrashed(didCrash)
        return true
    }
}
