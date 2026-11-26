package com.sesbyte.sesnet.browser

import android.webkit.DownloadListener

/**
 * TV-optimized implementation of [DownloadListener] that intercepts webview download events.
 */
class TvDownloadListener(
    private val onDownloadRequested: (
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimetype: String,
        contentLength: Long
    ) -> Unit
) : DownloadListener {

    override fun onDownloadStart(
        url: String?,
        userAgent: String?,
        contentDisposition: String?,
        mimetype: String?,
        contentLength: Long
    ) {
        val targetUrl = url ?: return
        onDownloadRequested(
            targetUrl,
            userAgent ?: "",
            contentDisposition ?: "",
            mimetype ?: "",
            contentLength
        )
    }
}
