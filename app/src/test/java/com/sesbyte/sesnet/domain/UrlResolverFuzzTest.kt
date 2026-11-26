package com.sesbyte.sesnet.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random

/**
 * Fuzz and adversarial security tests for UrlResolver (HFR-21, NFR-S3, Section 4.5).
 * Tests hundreds of adversarial, malformed, and randomized inputs ensuring:
 * 1. Zero exceptions thrown.
 * 2. All dangerous/unknown schemes are blocked or sanitized to search.
 * 3. Resolved URLs are strictly http:// or https://.
 */
class UrlResolverFuzzTest {

    private val random = Random(42)

    @Test
    fun maliciousSchemes_areAlwaysBlocked() {
        val dangerousInputs = listOf(
            "javascript:alert(1)",
            "JAVASCRIPT:alert(document.cookie)",
            "  javascript:prompt(1)",
            "file:///etc/passwd",
            "FILE:///android_asset/something",
            "content://com.android.providers.media.documents/document/image%3A1",
            "intent://scan/#Intent;scheme=zxing;package=com.google.zxing.client.android;end",
            "data:text/html;base64,PHNjcmlwdD5hbGVydCgxKTwvc2NyaXB0Pg==",
            "chrome://flags",
            "about:config",
            "about:crash",
            "ftp://ftp.example.com/file.zip",
            "mailto:admin@example.com",
            "tel:+1234567890",
            "market://details?id=com.example"
        )

        for (input in dangerousInputs) {
            val result = UrlResolver.resolve(input)
            assertTrue(
                "Input '$input' must be resolved to Blocked, but was: $result",
                result is UrlResolution.Blocked
            )
        }
    }

    @Test
    fun randomCharacterFuzzing_neverThrowsException() {
        val charPool = ('a'..'z') + ('A'..'Z') + ('0'..'9') + listOf(
            '/', ':', '.', '?', '=', '&', '%', '#', ' ', '\t', '\n', '\u0000',
            '@', '!', '$', '^', '*', '(', ')', '<', '>', '{', '}', '[', ']',
            '\\', '"', '\'', ';', '~', '`', '—', '\u2022', '\u2605', '中', '文', 'ö', 'ä'
        )

        for (iteration in 1..500) {
            val length = random.nextInt(200)
            val sb = StringBuilder(length)
            for (i in 0 until length) {
                sb.append(charPool[random.nextInt(charPool.size)])
            }
            val input = sb.toString()

            val result = try {
                UrlResolver.resolve(input)
            } catch (t: Throwable) {
                throw AssertionError("UrlResolver threw exception on input: '$input'", t)
            }

            assertNotNull("Result must not be null", result)
            if (result is UrlResolution.Url) {
                val urlLower = result.url.lowercase()
                assertTrue(
                    "UrlResolution.Url must start with http:// or https://, but was: ${result.url}",
                    urlLower.startsWith("http://") || urlLower.startsWith("https://")
                )
                assertFalse("Url must not contain javascript:", urlLower.contains("javascript:"))
                assertFalse("Url must not contain file:", urlLower.contains("file://"))
            }
        }
    }

    @Test
    fun extremelyLongInput_handledWithoutOomOrStackOverflow() {
        val longString = "a".repeat(100_000)
        val result = UrlResolver.resolve(longString)
        assertTrue("Extremely long single word should resolve to Search", result is UrlResolution.Search)

        val longHost = "example." + "a".repeat(50_000) + ".com"
        val hostResult = UrlResolver.resolve(longHost)
        assertNotNull("Must handle long host", hostResult)
    }

    @Test
    fun boundaryPortsAndIps_handledCorrectly() {
        // Valid ports
        assertTrue(UrlResolver.resolve("example.com:80") is UrlResolution.Url)
        assertTrue(UrlResolver.resolve("example.com:8080") is UrlResolution.Url)
        assertTrue(UrlResolver.resolve("192.168.1.1:3000") is UrlResolution.Url)
        assertTrue(UrlResolver.resolve("localhost:8000") is UrlResolution.Url)

        // Invalid ports resolve to search
        assertTrue(UrlResolver.resolve("example.com:0") is UrlResolution.Search)
        assertTrue(UrlResolver.resolve("example.com:65536") is UrlResolution.Search)
        assertTrue(UrlResolver.resolve("example.com:999999") is UrlResolution.Search)
        assertTrue(UrlResolver.resolve("example.com:abc") is UrlResolution.Search)

        // Invalid IPs resolve to search
        assertTrue(UrlResolver.resolve("256.0.0.1") is UrlResolution.Search)
        assertTrue(UrlResolver.resolve("1.2.3.4.5") is UrlResolution.Search)
        assertTrue(UrlResolver.resolve("1.2.3") is UrlResolution.Search)
    }
}
