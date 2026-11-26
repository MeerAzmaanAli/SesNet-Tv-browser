package com.sesbyte.sesnet.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [CookieExpirationHelper] (FR-16, Section 4.5).
 */
class CookieExpirationHelperTest {

    @Test
    fun parseCookieNames_parsesSingleAndMultipleCookies() {
        val header = "session_id=abc123xyz; theme=dark; logged_in=true; empty="
        val names = CookieExpirationHelper.parseCookieNames(header)

        assertEquals(listOf("session_id", "theme", "logged_in", "empty"), names)
    }

    @Test
    fun parseCookieNames_handlesEmptyAndWhitespace() {
        assertTrue(CookieExpirationHelper.parseCookieNames(null).isEmpty())
        assertTrue(CookieExpirationHelper.parseCookieNames("   ").isEmpty())
        assertTrue(CookieExpirationHelper.parseCookieNames("; ; ;").isEmpty())
    }

    @Test
    fun parseCookieNames_deduplicatesNames() {
        val header = "token=1; token=2; other=3"
        val names = CookieExpirationHelper.parseCookieNames(header)

        assertEquals(listOf("token", "other"), names)
    }

    @Test
    fun resolveDomainHierarchy_extractsHostAndParentDomains() {
        val domains = CookieExpirationHelper.resolveDomainHierarchy("https://a.b.example.com:8080/path")
        assertEquals(listOf("a.b.example.com", "b.example.com", "example.com"), domains)
    }

    @Test
    fun resolveDomainHierarchy_handlesTwoLevelDomain() {
        val domains = CookieExpirationHelper.resolveDomainHierarchy("https://example.com/test")
        assertEquals(listOf("example.com"), domains)
    }

    @Test
    fun resolveDomainHierarchy_handlesPlainHost() {
        val domains = CookieExpirationHelper.resolveDomainHierarchy("localhost")
        assertEquals(listOf("localhost"), domains)
    }

    @Test
    fun buildExpirationHeaders_createsPathAndDomainVariants() {
        val headers = CookieExpirationHelper.buildExpirationHeaders("auth_token", "example.com")

        assertEquals(
            listOf(
                "auth_token=; Max-Age=0; path=/",
                "auth_token=; Max-Age=0; domain=example.com; path=/",
                "auth_token=; Max-Age=0; domain=.example.com; path=/"
            ),
            headers
        )
    }

    @Test
    fun buildExpirationHeaders_rejectsEmptyName() {
        val headers = CookieExpirationHelper.buildExpirationHeaders("", "example.com")
        assertTrue(headers.isEmpty())
    }
}
