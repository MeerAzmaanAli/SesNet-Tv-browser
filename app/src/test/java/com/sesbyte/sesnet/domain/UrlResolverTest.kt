package com.sesbyte.sesnet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 65+ Table-driven test cases for UrlResolver (FR-02, HFR-21, Section 4.5).
 * Written test-first before UrlResolver implementation.
 */
class UrlResolverTest {

    data class TestCase(
        val input: String,
        val engine: SearchEngine = SearchEngine.DUCK_DUCK_GO,
        val expectedType: ExpectedType,
        val expectedPayload: String
    )

    enum class ExpectedType { URL, SEARCH, BLOCKED }

    private val testCases = listOf(
        // === 1. Exact HTTP / HTTPS URLs (Keep as typed) ===
        TestCase("https://www.google.com", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://www.google.com"),
        TestCase("http://example.com", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "http://example.com"),
        TestCase("https://en.wikipedia.org/wiki/Android_TV", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://en.wikipedia.org/wiki/Android_TV"),
        TestCase("http://insecure-site.org/page?id=123", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "http://insecure-site.org/page?id=123"),
        TestCase("https://github.com/torvalds/linux#readme", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://github.com/torvalds/linux#readme"),
        TestCase("http://example.com:8080/api/v1", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "http://example.com:8080/api/v1"),

        // === 2. Dotted Domain Names (Prepend https://) ===
        TestCase("google.com", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://google.com"),
        TestCase("www.youtube.com", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://www.youtube.com"),
        TestCase("reddit.com", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://reddit.com"),
        TestCase("en.wikipedia.org", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://en.wikipedia.org"),
        TestCase("bbc.co.uk", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://bbc.co.uk"),
        TestCase("news.ycombinator.com", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://news.ycombinator.com"),
        TestCase("sub.domain.example.org", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://sub.domain.example.org"),
        TestCase("twitch.tv", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://twitch.tv"),
        TestCase("github.io", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://github.io"),
        TestCase("developer.android.com/design", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://developer.android.com/design"),
        TestCase("example.com/path?foo=bar#section", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://example.com/path?foo=bar#section"),
        TestCase("example.com:8080", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://example.com:8080"),
        TestCase("server.internal:9000/dashboard", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://server.internal:9000/dashboard"),

        // === 3. Localhost and IP Addresses ===
        TestCase("localhost", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://localhost"),
        TestCase("localhost:3000", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://localhost:3000"),
        TestCase("localhost:8080/test", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://localhost:8080/test"),
        TestCase("http://localhost:8000", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "http://localhost:8000"),
        TestCase("127.0.0.1", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://127.0.0.1"),
        TestCase("127.0.0.1:8080", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://127.0.0.1:8080"),
        TestCase("192.168.1.1", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://192.168.1.1"),
        TestCase("192.168.0.100:8443/login", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://192.168.0.100:8443/login"),
        TestCase("10.0.0.1", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://10.0.0.1"),
        TestCase("http://192.168.1.1", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "http://192.168.1.1"),
        TestCase("[::1]", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://[::1]"),
        TestCase("[::1]:8080", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://[::1]:8080"),

        // === 4. Whitespace Trimming ===
        TestCase("  https://example.com  ", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://example.com"),
        TestCase("  reddit.com  ", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://reddit.com"),
        TestCase("   localhost:8080   ", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://localhost:8080"),
        TestCase("  192.168.1.1  ", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://192.168.1.1"),

        // === 5. Blocked Security Schemes (HFR-21) ===
        TestCase("javascript:alert('xss')", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Blocked scheme"),
        TestCase("JAVASCRIPT:void(0)", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Blocked scheme"),
        TestCase("file:///sdcard/Download/test.apk", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Blocked scheme"),
        TestCase("file:///etc/hosts", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Blocked scheme"),
        TestCase("intent://scan/#Intent;scheme=zxing;end", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Blocked scheme"),
        TestCase("data:text/html,<h1>Hello</h1>", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Blocked scheme"),
        TestCase("content://media/external/images/media", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Blocked scheme"),
        TestCase("chrome://settings", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Blocked scheme"),
        TestCase("about:blank", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Blocked scheme"),

        // === 6. Unsupported Protocol Schemes (HFR-21) ===
        TestCase("mailto:support@example.com", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Scheme not supported"),
        TestCase("tel:+1234567890", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Scheme not supported"),
        TestCase("market://details?id=com.netflix.ninja", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Scheme not supported"),
        TestCase("ftp://files.example.com", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Blocked scheme"),

        // === 7. Search Queries with Different Engines (FR-19) ===
        TestCase("android tv browser", SearchEngine.DUCK_DUCK_GO, ExpectedType.SEARCH, "https://duckduckgo.com/?q=android+tv+browser"),
        TestCase("android tv browser", SearchEngine.GOOGLE, ExpectedType.SEARCH, "https://www.google.com/search?q=android+tv+browser"),
        TestCase("android tv browser", SearchEngine.BING, ExpectedType.SEARCH, "https://www.bing.com/search?q=android+tv+browser"),
        TestCase("weather today", SearchEngine.DUCK_DUCK_GO, ExpectedType.SEARCH, "https://duckduckgo.com/?q=weather+today"),
        TestCase("what is the time in tokyo", SearchEngine.GOOGLE, ExpectedType.SEARCH, "https://www.google.com/search?q=what+is+the+time+in+tokyo"),
        TestCase("kotlin coroutines tutorial", SearchEngine.BING, ExpectedType.SEARCH, "https://www.bing.com/search?q=kotlin+coroutines+tutorial"),
        TestCase("c++ 20 features", SearchEngine.DUCK_DUCK_GO, ExpectedType.SEARCH, "https://duckduckgo.com/?q=c%2B%2B+20+features"),
        TestCase("50% discount", SearchEngine.GOOGLE, ExpectedType.SEARCH, "https://www.google.com/search?q=50%25+discount"),
        TestCase("tv & movie showtimes", SearchEngine.DUCK_DUCK_GO, ExpectedType.SEARCH, "https://duckduckgo.com/?q=tv+%26+movie+showtimes"),

        // === 8. Single Words & Ambiguous Text (Search queries) ===
        TestCase("hello", SearchEngine.DUCK_DUCK_GO, ExpectedType.SEARCH, "https://duckduckgo.com/?q=hello"),
        TestCase("test", SearchEngine.DUCK_DUCK_GO, ExpectedType.SEARCH, "https://duckduckgo.com/?q=test"),
        TestCase("wikipedia", SearchEngine.DUCK_DUCK_GO, ExpectedType.SEARCH, "https://duckduckgo.com/?q=wikipedia"),
        TestCase("youtube", SearchEngine.GOOGLE, ExpectedType.SEARCH, "https://www.google.com/search?q=youtube"),
        TestCase("netflix", SearchEngine.BING, ExpectedType.SEARCH, "https://www.bing.com/search?q=netflix"),

        // === 9. Internationalized Domain Names (IDN) ===
        TestCase("münchen.de", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://münchen.de"),
        TestCase("xn--fsqu00a.xn--0zwm56d", SearchEngine.DUCK_DUCK_GO, ExpectedType.URL, "https://xn--fsqu00a.xn--0zwm56d"),

        // === 10. Blank & Empty Inputs ===
        TestCase("", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Empty input"),
        TestCase("   ", SearchEngine.DUCK_DUCK_GO, ExpectedType.BLOCKED, "Empty input")
    )

    @Test
    fun executeAllTableDrivenTestCases() {
        assertTrue("Must contain at least 60 test cases (found ${testCases.size})", testCases.size >= 60)

        for ((index, tc) in testCases.withIndex()) {
            val result = UrlResolver.resolve(tc.input, tc.engine)
            when (tc.expectedType) {
                ExpectedType.URL -> {
                    assertTrue(
                        "Case #$index [${tc.input}] expected Url but got $result",
                        result is UrlResolution.Url
                    )
                    assertEquals(
                        "Case #$index [${tc.input}] URL payload mismatch",
                        tc.expectedPayload,
                        (result as UrlResolution.Url).url
                    )
                }
                ExpectedType.SEARCH -> {
                    assertTrue(
                        "Case #$index [${tc.input}] expected Search but got $result",
                        result is UrlResolution.Search
                    )
                    assertEquals(
                        "Case #$index [${tc.input}] Search URL mismatch",
                        tc.expectedPayload,
                        (result as UrlResolution.Search).queryUrl
                    )
                }
                ExpectedType.BLOCKED -> {
                    assertTrue(
                        "Case #$index [${tc.input}] expected Blocked but got $result",
                        result is UrlResolution.Blocked
                    )
                }
            }
        }
    }
}
