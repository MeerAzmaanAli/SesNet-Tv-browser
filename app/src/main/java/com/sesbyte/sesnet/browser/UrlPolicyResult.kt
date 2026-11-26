package com.sesbyte.sesnet.browser

/**
 * Result classification from [UrlPolicy] navigation evaluation (HFR-21, Section 4.5).
 */
sealed interface UrlPolicyResult {

    /**
     * URL is permitted to be loaded by WebView (http, https, about:blank).
     */
    data object Allow : UrlPolicyResult

    /**
     * URL targets internal tvbrowse-internal:// action handler.
     */
    data class Internal(val action: InternalAction) : UrlPolicyResult

    /**
     * URL scheme is prohibited due to security risks (javascript, file, intent, content, etc.).
     */
    data class Block(val reason: String) : UrlPolicyResult

    /**
     * URL scheme is not supported on TVBrowse (mailto, tel, market, etc.).
     */
    data class Unsupported(val scheme: String, val message: String) : UrlPolicyResult
}
