package com.sesbyte.sesnet.domain

/**
 * Pure URL and search query resolution engine for TVBrowse (FR-02, HFR-21, Section 4.5).
 *
 * Resolves raw text entered via on-screen keyboard, voice, or remote into either:
 * - Direct [UrlResolution.Url] with scheme guaranteed (keeps http/https or prepends https://)
 * - [UrlResolution.Search] via the specified [SearchEngine]
 * - [UrlResolution.Blocked] for malicious, invalid, or unsupported schemes
 *
 * Architecture rules: Pure Kotlin, zero android.* imports, stateless pure function.
 */
object UrlResolver {

    private val BLOCKED_SCHEMES = listOf(
        "javascript:",
        "file:",
        "intent:",
        "data:",
        "content:",
        "chrome:",
        "about:",
        "ftp:"
    )

    private val UNSUPPORTED_SCHEMES = listOf(
        "mailto:",
        "tel:",
        "market:"
    )

    private val IPV4_REGEX = Regex(
        "^(?:(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\\.){3}(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)$"
    )

    private val IPV6_AUTHORITY_REGEX = Regex(
        "^\\[[0-9a-fA-F:]+\\](?::\\d{1,5})?$"
    )

    private val DOMAIN_LABEL_REGEX = Regex(
        "^[\\p{L}\\p{N}](?:[\\p{L}\\p{N}-]*[\\p{L}\\p{N}])?$"
    )

    /**
     * Resolves [rawInput] against browser security rules and syntax patterns.
     *
     * @param rawInput Raw text entered by the user.
     * @param engine Target search engine to formulate queries.
     * @return [UrlResolution] representing the action to take.
     */
    fun resolve(
        rawInput: String?,
        engine: SearchEngine = SearchEngine.DUCK_DUCK_GO
    ): UrlResolution {
        val trimmed = rawInput?.trim() ?: ""
        if (trimmed.isEmpty()) {
            return UrlResolution.Blocked("Empty input")
        }

        val lower = trimmed.lowercase()

        // 1. Blocked security schemes (HFR-21)
        if (BLOCKED_SCHEMES.any { lower.startsWith(it) }) {
            return UrlResolution.Blocked("Blocked scheme")
        }

        // 2. Unsupported protocol schemes (HFR-21)
        if (UNSUPPORTED_SCHEMES.any { lower.startsWith(it) }) {
            return UrlResolution.Blocked("Scheme not supported")
        }

        // 3. Exact HTTP / HTTPS URLs (keep as typed)
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return UrlResolution.Url(trimmed)
        }

        // 4. Any whitespace in un-schemed input resolves to Search query
        if (trimmed.any { it.isWhitespace() }) {
            return UrlResolution.Search(engine.buildQueryUrl(trimmed))
        }

        // 5. Host-like inputs (dotted domain, localhost, IPv4, IPv6, port, path)
        if (isHostLike(trimmed)) {
            return UrlResolution.Url("https://$trimmed")
        }

        // 6. Non-host words or single tokens resolve to search
        return UrlResolution.Search(engine.buildQueryUrl(trimmed))
    }

    /**
     * Inspects whether [input] resembles a network host (domain, localhost, IP) with optional port/path.
     */
    private fun isHostLike(input: String): Boolean {
        val authority = input.takeWhile { it != '/' && it != '?' && it != '#' }
        if (authority.isEmpty()) return false

        // Check IPv6 bracketed host
        if (authority.startsWith("[")) {
            return IPV6_AUTHORITY_REGEX.matches(authority)
        }

        // Extract host and optional port
        val colonIndex = authority.lastIndexOf(':')
        val host: String
        if (colonIndex != -1) {
            val portPart = authority.substring(colonIndex + 1)
            val port = portPart.toIntOrNull()
            if (port == null || port !in 1..65535) {
                return false
            }
            host = authority.substring(0, colonIndex)
        } else {
            host = authority
        }

        if (host.isEmpty()) return false

        // Check localhost
        if (host.equals("localhost", ignoreCase = true)) {
            return true
        }

        // Check IPv4
        if (IPV4_REGEX.matches(host)) {
            return true
        }

        // Check dotted domain name
        return isValidDomain(host)
    }

    /**
     * Validates whether [host] consists of valid domain labels with a non-numeric TLD of at least 2 chars.
     */
    private fun isValidDomain(host: String): Boolean {
        val labels = host.split('.')
        if (labels.size < 2) return false

        for (label in labels) {
            if (label.isEmpty() || !DOMAIN_LABEL_REGEX.matches(label)) {
                return false
            }
        }

        val tld = labels.last()
        // TLD must be at least 2 characters and not all digits
        if (tld.length < 2 || tld.all { it.isDigit() }) {
            return false
        }

        return true
    }
}
