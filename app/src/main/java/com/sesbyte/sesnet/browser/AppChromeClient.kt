package com.sesbyte.sesnet.browser

import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.View
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.PermissionRequest
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView

/**
 * Custom [WebChromeClient] managing loading progress, document title, favicons,
 * popup window routing, DRM permission policy, TV dialogs, and video hooks
 * (HFR-22, HFR-23, HFR-24, HFR-25, HFR-29, Section 4.5).
 */
class AppChromeClient(
    private val browserController: BrowserController? = null,
    private val onIconReceived: ((bitmap: Bitmap, url: String) -> Unit)? = null,
    private val onPermissionRequested: ((request: PermissionRequest) -> Unit)? = null,
    private val onJsAlertRequested: ((url: String, message: String, result: JsResult) -> Boolean)? = null,
    private val onJsConfirmRequested: ((url: String, message: String, result: JsResult) -> Boolean)? = null,
    private val onJsPromptRequested: ((url: String, message: String, defaultValue: String, result: JsPromptResult) -> Boolean)? = null,
    private val onFileChooserUnsupported: ((message: String) -> Unit)? = null,
    private val onShowCustomViewRequested: ((view: View, callback: CustomViewCallback) -> Unit)? = null,
    private val onHideCustomViewRequested: (() -> Unit)? = null
) : WebChromeClient() {

    override fun onProgressChanged(view: WebView?, newProgress: Int) {
        super.onProgressChanged(view, newProgress)
        browserController?.onProgressChanged(newProgress)
    }

    override fun onReceivedTitle(view: WebView?, title: String?) {
        super.onReceivedTitle(view, title)
        if (title != null) {
            browserController?.onReceivedTitle(title)
        }
    }

    override fun onReceivedIcon(view: WebView?, icon: Bitmap?) {
        super.onReceivedIcon(view, icon)
        if (icon != null) {
            onIconReceived?.invoke(icon, view?.url ?: "")
        }
    }

    override fun onCreateWindow(
        view: WebView?,
        isDialog: Boolean,
        isUserGesture: Boolean,
        resultMsg: Message?
    ): Boolean {
        // Popups and target=_blank load in the same WebView (single-window model, HFR-22)
        if (resultMsg != null && view != null) {
            val href = view.hitTestResult.extra
            if (!href.isNullOrBlank()) {
                view.loadUrl(href)
                return false
            }
            val transport = resultMsg.obj as? WebView.WebViewTransport
            if (transport != null) {
                val tempWv = WebView(view.context).apply {
                    webViewClient = object : android.webkit.WebViewClient() {
                        override fun shouldOverrideUrlLoading(wv: WebView?, request: android.webkit.WebResourceRequest?): Boolean {
                            val target = request?.url?.toString()
                            if (!target.isNullOrBlank()) view.loadUrl(target)
                            destroy()
                            return true
                        }
                    }
                }
                transport.webView = tempWv
                resultMsg.sendToTarget()
                return true
            }
        }
        return false
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        if (request == null) return
        if (onPermissionRequested != null) {
            onPermissionRequested.invoke(request)
            return
        }

        // Apply strict TV permission policy: allow DRM/EME, deny others (HFR-23)
        val resources = request.resources ?: emptyArray()
        val granted = PermissionPolicy.evaluate(resources)
        if (granted.isNotEmpty()) {
            request.grant(granted)
        } else {
            request.deny()
        }
    }

    override fun onJsAlert(
        view: WebView?,
        url: String?,
        message: String?,
        result: JsResult?
    ): Boolean {
        val safeUrl = url ?: ""
        val safeMessage = message ?: ""
        if (onJsAlertRequested != null && result != null) {
            return onJsAlertRequested.invoke(safeUrl, safeMessage, result)
        }
        result?.cancel()
        return true
    }

    override fun onJsConfirm(
        view: WebView?,
        url: String?,
        message: String?,
        result: JsResult?
    ): Boolean {
        val safeUrl = url ?: ""
        val safeMessage = message ?: ""
        if (onJsConfirmRequested != null && result != null) {
            return onJsConfirmRequested.invoke(safeUrl, safeMessage, result)
        }
        result?.cancel()
        return true
    }

    override fun onJsPrompt(
        view: WebView?,
        url: String?,
        message: String?,
        defaultValue: String?,
        result: JsPromptResult?
    ): Boolean {
        val safeUrl = url ?: ""
        val safeMessage = message ?: ""
        val safeDefault = defaultValue ?: ""
        if (onJsPromptRequested != null && result != null) {
            return onJsPromptRequested.invoke(safeUrl, safeMessage, safeDefault, result)
        }
        result?.cancel()
        return true
    }

    override fun onShowFileChooser(
        webView: WebView?,
        filePathCallback: ValueCallback<Array<Uri>>?,
        fileChooserParams: FileChooserParams?
    ): Boolean {
        // File selection / uploads are not supported on TV (HFR-24, Section 4.5)
        filePathCallback?.onReceiveValue(null)
        onFileChooserUnsupported?.invoke("File upload is not supported on Android TV.")
        return false
    }

    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
        if (view != null && callback != null) {
            onShowCustomViewRequested?.invoke(view, callback)
        }
    }

    override fun onHideCustomView() {
        onHideCustomViewRequested?.invoke()
    }
}
