package com.sesbyte.sesnet.browser

import android.webkit.HttpAuthHandler
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebView
import com.sesbyte.sesnet.domain.UserAgentMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Default implementation of [BrowserController] wrapping [WebViewHolder] (FR-10, Section 4.5).
 *
 * Progress updates are throttled via [ProgressThrottler] (max once per 100 ms or >= 5% change).
 * Must be accessed on the main thread only.
 */
class DefaultBrowserController(
    private val webViewHolder: WebViewHolder? = null,
    private val progressThrottler: ProgressThrottler = ProgressThrottler(),
    private val webViewProvider: () -> WebView? = { webViewHolder?.getOrCreateWebView() },
    private val siteDataManager: SiteDataManager? = null,
    private val coroutineScope: CoroutineScope? = null
) : BrowserController {

    private val _state = MutableStateFlow(BrowserState())
    override val state: StateFlow<BrowserState> = _state.asStateFlow()

    private val webView: WebView?
        get() = webViewProvider()

    private var clientsAttached: Boolean = false
    private var shouldClearHistoryOnNextLoad: Boolean = false
    private var customViewCallbackShow: ((android.view.View, android.webkit.WebChromeClient.CustomViewCallback) -> Unit)? = null
    private var customViewCallbackHide: (() -> Unit)? = null

    override fun setCustomViewCallbacks(
        onShow: ((android.view.View, android.webkit.WebChromeClient.CustomViewCallback) -> Unit)?,
        onHide: (() -> Unit)?
    ) {
        customViewCallbackShow = onShow
        customViewCallbackHide = onHide
    }

    /**
     * Attaches [AppWebViewClient] and [AppChromeClient] to the given [WebView].
     */
    fun attachClientsToWebView(
        wv: WebView,
        onInternalAction: (InternalAction) -> Unit = {},
        onShowCustomView: ((android.view.View, android.webkit.WebChromeClient.CustomViewCallback) -> Unit)? = null,
        onHideCustomView: (() -> Unit)? = null,
        onDownloadRequested: ((url: String, userAgent: String, contentDisposition: String, mimeType: String, contentLength: Long) -> Unit)? = null
    ) {
        lateinit var client: AppWebViewClient
        client = AppWebViewClient(
            browserController = this,
            onInternalAction = { action ->
                when (action) {
                    InternalAction.RETRY -> reload()
                    InternalAction.BACK -> {
                        client.cancelSsl()
                        goBack()
                    }
                    InternalAction.PROCEED -> {
                        val proceedUrl = client.proceedSsl()
                        if (!proceedUrl.isNullOrBlank()) loadUrl(proceedUrl) else reload()
                    }
                    else -> onInternalAction(action)
                }
            },
            onErrorPageRequired = { desc, failingUrl ->
                val t = try { wv.context.assets.open("error.html").bufferedReader().use { it.readText() } } catch (_: Exception) { "" }
                if (t.isNotBlank()) ErrorPageRenderer.loadHtml(wv, ErrorPageRenderer.renderErrorPage(t, message = desc, failingUrl = failingUrl))
            },
            onSslErrorOccurred = { error, failingUrl ->
                val t = try { wv.context.assets.open("ssl.html").bufferedReader().use { it.readText() } } catch (_: Exception) { "" }
                if (t.isNotBlank()) ErrorPageRenderer.loadHtml(wv, ErrorPageRenderer.renderSslErrorPage(t, message = error.toString(), failingUrl = failingUrl))
            },
            onHttpAuthRequested = { host, realm, handler ->
                onHttpAuthRequested(host, realm, handler)
            }
        )
        wv.webViewClient = client
        wv.webChromeClient = AppChromeClient(
            browserController = this,
            onShowCustomViewRequested = onShowCustomView ?: customViewCallbackShow,
            onHideCustomViewRequested = onHideCustomView ?: customViewCallbackHide,
            onJsAlertRequested = { _, message, result -> onJsAlertRequested(message, result); true },
            onJsConfirmRequested = { _, message, result -> onJsConfirmRequested(message, result); true },
            onJsPromptRequested = { _, message, def, result -> onJsPromptRequested(message, def, result); true }
        )
        if (onDownloadRequested != null) {
            wv.setDownloadListener(TvDownloadListener(onDownloadRequested))
        }
        clientsAttached = true
    }

    override fun loadUrl(url: String) {
        progressThrottler.reset()
        val isHttps = url.startsWith("https://", ignoreCase = true)
        _state.update { it.copy(url = url, isLoading = true, progress = 0, isSecure = isHttps, error = null, canGoBack = false, canGoForward = false) }
        val wv = webView
        if (wv != null) {
            if (!clientsAttached) attachClientsToWebView(wv)
            if (shouldClearHistoryOnNextLoad) wv.clearHistory()
            wv.loadUrl(url)
        }
    }

    override fun clearOnHome() {
        shouldClearHistoryOnNextLoad = true
        val wv = webView
        wv?.stopLoading()
        wv?.loadUrl("about:blank")
        wv?.clearHistory()
        _state.update { BrowserState(url = null, title = null, progress = 0, isLoading = false, canGoBack = false, canGoForward = false) }
    }

    override fun goBack(): Boolean {
        val wv = webView ?: return false
        if (wv.canGoBack()) {
            wv.goBack()
            return true
        }
        return false
    }

    override fun goForward(): Boolean {
        val wv = webView ?: return false
        if (wv.canGoForward()) {
            wv.goForward()
            return true
        }
        return false
    }

    override fun reload() {
        webView?.reload()
    }

    override fun stopLoading() {
        webView?.stopLoading()
        _state.update { it.copy(isLoading = false) }
    }

    override fun setZoom(zoomPercent: Int) {
        val clampedZoom = zoomPercent.coerceIn(50, 300)
        webView?.settings?.textZoom = clampedZoom
        _state.update { it.copy(zoom = clampedZoom) }
    }

    override fun setUserAgentMode(mode: UserAgentMode) {
        val wv = webView ?: return
        val defaultUa = wv.settings.userAgentString ?: ""
        wv.settings.userAgentString = UserAgents.resolveUserAgent(defaultUa, mode)
    }

    override fun clearSiteData(origin: String) {
        coroutineScope?.launch {
            siteDataManager?.clearSiteData(origin)
        }
    }

    override fun clearCache() {
        val wv = webView ?: return
        siteDataManager?.clearCache(wv)
    }

    override fun clearAllData() {
        coroutineScope?.launch {
            siteDataManager?.clearAllData(webView)
        }
    }

    override fun restoreSession(url: String, zoomPercent: Int, mode: UserAgentMode) {
        setZoom(zoomPercent)
        setUserAgentMode(mode)
        loadUrl(url)
    }

    override fun onProgressChanged(newProgress: Int) {
        if (progressThrottler.shouldEmit(newProgress)) {
            _state.update {
                it.copy(
                    progress = newProgress,
                    isLoading = newProgress < 100
                )
            }
        }
    }

    override fun onReceivedTitle(title: String) {
        _state.update { it.copy(title = title) }
    }

    override fun onPageStarted(url: String) {
        if (url == "about:blank") {
            _state.update { it.copy(url = null, title = null, isLoading = false, progress = 0, canGoBack = false, canGoForward = false) }
            return
        }
        progressThrottler.reset()
        val isHttps = url.startsWith("https://", ignoreCase = true)
        val wv = webView
        _state.update {
            val canBack = if (shouldClearHistoryOnNextLoad) false else (wv?.canGoBack() ?: it.canGoBack)
            it.copy(
                url = url,
                isLoading = true,
                progress = 0,
                isSecure = isHttps,
                canGoBack = canBack,
                canGoForward = wv?.canGoForward() ?: it.canGoForward,
                error = null
            )
        }
    }

    override fun onPageFinished(url: String) {
        val wv = webView
        if (shouldClearHistoryOnNextLoad && url != "about:blank") {
            wv?.clearHistory()
            shouldClearHistoryOnNextLoad = false
        }
        val canBack = if (url == "about:blank" || shouldClearHistoryOnNextLoad) false else (wv?.canGoBack() ?: false)
        val canFwd = if (url == "about:blank") false else (wv?.canGoForward() ?: false)
        _state.update {
            it.copy(
                isLoading = false,
                progress = 100,
                canGoBack = canBack,
                canGoForward = canFwd
            )
        }
    }

    override fun onReceivedError(error: String) {
        _state.update { it.copy(error = error, isLoading = false) }
    }

    override fun setFullscreen(isFullscreen: Boolean) {
        _state.update { it.copy(isFullscreen = isFullscreen) }
    }

    override fun dismissActiveDialog() {
        when (val d = _state.value.activeDialog) {
            is BrowserDialog.Alert -> d.onConfirm()
            is BrowserDialog.Confirm -> d.onCancel()
            is BrowserDialog.Prompt -> d.onCancel()
            is BrowserDialog.HttpAuth -> d.onCancel()
            is BrowserDialog.DownloadConfirm -> d.onCancel()
            null -> Unit
        }
        _state.update { it.copy(activeDialog = null) }
    }

    fun showDownloadConfirm(fileName: String, totalBytes: Long, url: String, onConfirm: () -> Unit, onCancel: () -> Unit = {}) {
        _state.update {
            it.copy(activeDialog = BrowserDialog.DownloadConfirm(fileName, totalBytes, url,
                onConfirm = { _state.update { s -> s.copy(activeDialog = null) }; onConfirm() },
                onCancel = { _state.update { s -> s.copy(activeDialog = null) }; onCancel() }))
        }
    }

    override fun onJsAlertRequested(message: String, result: JsResult) {
        _state.update { it.copy(activeDialog = BrowserDialog.Alert(message) { result.confirm(); _state.update { s -> s.copy(activeDialog = null) } }) }
    }

    override fun onJsConfirmRequested(message: String, result: JsResult) {
        _state.update { it.copy(activeDialog = BrowserDialog.Confirm(message, { result.confirm(); _state.update { s -> s.copy(activeDialog = null) } }, { result.cancel(); _state.update { s -> s.copy(activeDialog = null) } })) }
    }

    override fun onJsPromptRequested(message: String, defaultValue: String, result: JsPromptResult) {
        _state.update { it.copy(activeDialog = BrowserDialog.Prompt(message, defaultValue, { v -> result.confirm(v); _state.update { s -> s.copy(activeDialog = null) } }, { result.cancel(); _state.update { s -> s.copy(activeDialog = null) } })) }
    }

    override fun onHttpAuthRequested(host: String, realm: String, handler: HttpAuthHandler) {
        _state.update { it.copy(activeDialog = BrowserDialog.HttpAuth(host, realm, { u, p -> handler.proceed(u, p); _state.update { s -> s.copy(activeDialog = null) } }, { handler.cancel(); _state.update { s -> s.copy(activeDialog = null) } })) }
    }
}
