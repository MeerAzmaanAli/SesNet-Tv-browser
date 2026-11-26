package com.sesbyte.sesnet.browser

import java.net.URI

/**
 * Pure helper for calculating cookie invalidation strings and domain hierarchy (FR-16, Section 4.5).
 */
object CookieExpirationHelper {

    /**
     * Extracts host and parent domains from a given URL or origin string.
     * Example: "https://a.b.example.com:8080" -> ["a.b.example.com", "b.example.com", "example.com"]
     */
    fun resolveDomainHierarchy(origin: String): List<String> {
        val host = try {
            val uri = URI(if (!origin.contains("://")) "http://$origin" else origin)
            uri.host ?: origin.substringBefore(":").substringAfter("//").substringBefore("/")
        } catch (_: Exception) {
            origin
        }.trim().lowercase()

        if (host.isEmpty()) return emptyList()

        val parts = host.split(".")
        if (parts.size <= 2) return listOf(host)

        val domains = mutableListOf<String>()
        domains.add(host)

        for (i in 1 until parts.size - 1) {
            val parent = parts.subList(i, parts.size).joinToString(".")
            domains.add(parent)
        }

        return domains
    }

    /**
     * Generates cookie expiration strings (Max-Age=0) across host and domain variants.
     */
    fun buildExpirationHeaders(cookieName: String, domain: String): List<String> {
        val trimmedName = cookieName.trim()
        if (trimmedName.isEmpty()) return emptyList()

        val trimmedDomain = domain.trim().lowercase()
        return listOf(
            "$trimmedName=; Max-Age=0; path=/",
            "$trimmedName=; Max-Age=0; domain=$trimmedDomain; path=/",
            "$trimmedName=; Max-Age=0; domain=.$trimmedDomain; path=/"
        )
    }

    /**
     * Parses raw cookie header into individual unique cookie names.
     * Example: "foo=123; bar=abc; baz" -> ["foo", "bar", "baz"]
     */
    fun parseCookieNames(cookieHeader: String?): List<String> {
        if (cookieHeader.isNullOrBlank()) return emptyList()
        return cookieHeader.split(";")
            .map { it.substringBefore("=").trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }
}
