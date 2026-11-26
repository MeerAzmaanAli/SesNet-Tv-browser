package com.sesbyte.sesnet.domain

/**
 * Built-in site compatibility profile table (HFR-43, D-017).
 *
 * Provides sensible initial [SiteSettings] (user-agent mode and zoom level) for
 * popular and seeded origins so first-run experiences work seamlessly without
 * manual user configuration. User-defined [SiteSettings] always take precedence.
 *
 * Architecture rules: Pure Kotlin, zero android.* imports, stateless.
 */
object SiteCompatibilityProfile {

    /**
     * Built-in origin rules. Keyed by normalized host / domain.
     */
    private val BUILTIN_PROFILES: Map<String, SiteSettings> = mapOf(
        // YouTube requires TV mode user-agent for Leanback TV web interface (D-017)
        "youtube.com" to SiteSettings(userAgentMode = UserAgentMode.TV, zoomPercent = 100),
        "tv.youtube.com" to SiteSettings(userAgentMode = UserAgentMode.TV, zoomPercent = 100),
        "m.youtube.com" to SiteSettings(userAgentMode = UserAgentMode.TV, zoomPercent = 100),

        // Netflix web defaults to Desktop mode
        "netflix.com" to SiteSettings(userAgentMode = UserAgentMode.DESKTOP, zoomPercent = 100),

        // Reddit defaults to Desktop mode for full-featured view
        "reddit.com" to SiteSettings(userAgentMode = UserAgentMode.DESKTOP, zoomPercent = 100),

        // Wikipedia defaults to 120% zoom for comfortable reading on 1080p TV displays
        "wikipedia.org" to SiteSettings(userAgentMode = UserAgentMode.AUTO, zoomPercent = 120),

        // Google search defaults to Auto mode
        "google.com" to SiteSettings(userAgentMode = UserAgentMode.AUTO, zoomPercent = 100)
    )

    private val DEFAULT_FALLBACK = SiteSettings(
        userAgentMode = UserAgentMode.AUTO,
        zoomPercent = 100
    )

    /**
     * Resolves the built-in profile for a given [urlOrOrigin].
     *
     * Extracts host from [urlOrOrigin] and checks for exact match or parent domain match.
     * Returns [DEFAULT_FALLBACK] if no built-in profile matches.
     */
    fun getBuiltinProfile(urlOrOrigin: String): SiteSettings {
        val host = extractHost(urlOrOrigin) ?: return DEFAULT_FALLBACK

        // 1. Direct host match (e.g. "tv.youtube.com")
        BUILTIN_PROFILES[host]?.let { return it }

        // 2. Parent domain match (e.g. "en.wikipedia.org" -> "wikipedia.org")
        for ((domain, settings) in BUILTIN_PROFILES) {
            if (host.endsWith(".$domain")) {
                return settings
            }
        }

        return DEFAULT_FALLBACK
    }

    /**
     * Resolves effective settings for [urlOrOrigin], giving priority to [userOverride].
     */
    fun resolveEffectiveSettings(
        urlOrOrigin: String,
        userOverride: SiteSettings?
    ): SiteSettings {
        if (userOverride != null) {
            return userOverride
        }
        return getBuiltinProfile(urlOrOrigin)
    }

    /**
     * Extracts the host portion from a full URL, origin, or raw domain name.
     */
    fun extractHost(input: String): String? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null

        // Strip scheme if present
        val withoutScheme = if (trimmed.contains("://")) {
            trimmed.substringAfter("://")
        } else {
            trimmed
        }

        // Take host part before '/', ':', '?', '#'
        val hostCandidate = withoutScheme
            .takeWhile { it != '/' && it != ':' && it != '?' && it != '#' }
            .lowercase()

        return if (hostCandidate.isNotEmpty()) hostCandidate else null
    }

    /**
     * Extracts the canonical origin (scheme://host[:port]) from [url].
     */
    fun extractOrigin(url: String): String? {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return null

        val scheme = if (trimmed.contains("://")) {
            trimmed.substringBefore("://").lowercase()
        } else {
            "https"
        }

        val afterScheme = if (trimmed.contains("://")) {
            trimmed.substringAfter("://")
        } else {
            trimmed
        }

        val authority = afterScheme.takeWhile { it != '/' && it != '?' && it != '#' }
        if (authority.isEmpty()) return null

        return "$scheme://$authority"
    }
}
