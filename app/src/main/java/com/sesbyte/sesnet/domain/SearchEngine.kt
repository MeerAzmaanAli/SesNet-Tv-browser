package com.sesbyte.sesnet.domain

import kotlinx.serialization.Serializable
import java.net.URLEncoder

/**
 * Supported search engines for query dispatch (FR-19, Section 4.5).
 *
 * @param displayName User-facing name shown in settings.
 * @param queryTemplate URL template containing '%s' placeholder for query.
 */
@Serializable
enum class SearchEngine(
    val displayName: String,
    val queryTemplate: String
) {
    DUCK_DUCK_GO("DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    GOOGLE("Google", "https://www.google.com/search?q=%s"),
    BING("Bing", "https://www.bing.com/search?q=%s");

    /**
     * Builds a full search URL with the given [query] properly percent-encoded.
     */
    fun buildQueryUrl(query: String): String {
        val encoded = URLEncoder.encode(query, "UTF-8")
        return String.format(queryTemplate, encoded)
    }

    companion object {
        /**
         * Resolves a [SearchEngine] by display name (case-insensitive) or falls back to [DUCK_DUCK_GO].
         */
        fun fromDisplayName(name: String?): SearchEngine {
            if (name == null) return DUCK_DUCK_GO
            return entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) }
                ?: DUCK_DUCK_GO
        }

        /**
         * Resolves a [SearchEngine] by enum key name (case-insensitive) or falls back to [DUCK_DUCK_GO].
         */
        fun fromKey(key: String?): SearchEngine {
            if (key == null) return DUCK_DUCK_GO
            return entries.firstOrNull { it.name.equals(key, ignoreCase = true) }
                ?: DUCK_DUCK_GO
        }
    }
}
