package com.sesbyte.sesnet.domain

/**
 * Result of resolving a user input string in TVBrowse (FR-02, HFR-21).
 *
 * Returned by [UrlResolver.resolve] to signal whether the input is a valid direct URL,
 * a query to be dispatched through a search engine, or a blocked/unsupported scheme.
 */
sealed interface UrlResolution {

    /**
     * A valid destination URL ready for WebView navigation.
     *
     * @param url The fully-qualified HTTP or HTTPS URL.
     */
    data class Url(val url: String) : UrlResolution

    /**
     * A search query formulated with the user's selected search engine.
     *
     * @param queryUrl The complete search engine URL including the encoded query.
     */
    data class Search(val queryUrl: String) : UrlResolution

    /**
     * A disallowed, unsupported, or invalid input that must not be loaded.
     *
     * @param reason Human-readable explanation of why the input was blocked.
     */
    data class Blocked(val reason: String) : UrlResolution
}
