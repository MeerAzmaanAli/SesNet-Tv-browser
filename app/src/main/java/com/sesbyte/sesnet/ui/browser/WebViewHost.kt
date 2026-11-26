package com.sesbyte.sesnet.ui.browser

import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.sesbyte.sesnet.browser.WebViewHolder

/**
 * Compose wrapper hosting the classic [WebView] View instance (D-003, Section 4.3).
 *
 * Provides a borderless, full-screen viewport with zero persistent chrome (FR-08).
 */
@Composable
fun WebViewHost(
    webViewHolder: WebViewHolder,
    modifier: Modifier = Modifier,
    onWebViewReady: (WebView) -> Unit = {}
) {
    AndroidView(
        factory = { _ ->
            val webView = webViewHolder.getOrCreateWebView()
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                onWebViewReady(this)
            }
        },
        modifier = modifier.fillMaxSize()
    )
}
