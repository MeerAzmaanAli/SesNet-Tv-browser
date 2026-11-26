package com.sesbyte.sesnet.browser

/**
 * Policy enforcing navigation permissions and scheme security for WebView (HFR-21, Section 4.5, Section 4.8).
 *
 * Enforces:
 * - Allowed: `http:`, `https:`, `about:blank`, local error/ssl assets.
 * - Internal: `tvbrowse-internal://retry`, `tvbrowse-internal://home`, etc.
 * - Blocked: `javascript:`, `file:`, `intent:`, `data:`, `content:`, `chrome:`, dangerous `about:` schemes.
 * - Unsupported: `mailto:`, `tel:`, `market:`, `sms:`, `geo:`.
 */
object UrlPolicy {

    private const val INTERNAL_SCHEME_PREFIX = "tvbrowse-internal://"

    private val BLOCKED_SCHEME_PREFIXES = listOf(
        "javascript:",
        "file:",
        "intent:",
        "data:",
        "content:",
        "chrome:",
        "ftp:"
    )

    private val UNSUPPORTED_SCHEME_PREFIXES = mapOf(
        "mailto:" to "Email links are not supported on TVBrowse",
        "tel:" to "Telephone links are not supported on TVBrowse",
        "sms:" to "SMS messaging is not supported on TVBrowse",
        "market:" to "App store links are not supported on TVBrowse",
        "geo:" to "Map navigation links are not supported on TVBrowse"
    )

    /**
     * Evaluates [rawUrl] and returns its policy categorization.
     */
    fun evaluate(rawUrl: String?): UrlPolicyResult {
        val trimmed = rawUrl?.trim() ?: return UrlPolicyResult.Block("Empty URL")
        if (trimmed.isEmpty()) {
            return UrlPolicyResult.Block("Empty URL")
        }

        val lower = trimmed.lowercase()

        // 1. Allowed standard web schemes
        if (lower.startsWith("https://") || lower.startsWith("http://")) {
            return UrlPolicyResult.Allow
        }

        // 2. Initial blank canvas
        if (lower == "about:blank") {
            return UrlPolicyResult.Allow
        }

        // 3. Local asset templates
        if (lower.startsWith("file:///android_asset/error.html") ||
            lower.startsWith("file:///android_asset/ssl.html")
        ) {
            return UrlPolicyResult.Allow
        }

        // 4. Internal action scheme (Section 4.7)
        if (lower.startsWith(INTERNAL_SCHEME_PREFIX)) {
            val actionName = lower.removePrefix(INTERNAL_SCHEME_PREFIX).trim().trimEnd('/')
            val action = when (actionName) {
                "retry" -> InternalAction.RETRY
                "home" -> InternalAction.HOME
                "back" -> InternalAction.BACK
                "proceed" -> InternalAction.PROCEED
                else -> InternalAction.UNKNOWN
            }
            return UrlPolicyResult.Internal(action)
        }

        // 5. Unsupported TV schemes
        for ((prefix, message) in UNSUPPORTED_SCHEME_PREFIXES) {
            if (lower.startsWith(prefix)) {
                return UrlPolicyResult.Unsupported(prefix.removeSuffix(":"), message)
            }
        }

        // 6. Blocked / dangerous schemes
        for (prefix in BLOCKED_SCHEME_PREFIXES) {
            if (lower.startsWith(prefix)) {
                return UrlPolicyResult.Block("Scheme '${prefix.removeSuffix(":")}' is blocked for security")
            }
        }

        // 7. Disallow other about: schemes (e.g. about:flags, about:config)
        if (lower.startsWith("about:")) {
            return UrlPolicyResult.Block("Scheme 'about' is blocked for security")
        }

        // Unknown scheme defaults to Blocked
        return UrlPolicyResult.Block("Unknown or unsupported scheme in URL: $trimmed")
    }
}
