package com.sesbyte.sesnet.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Table-driven unit tests for [UrlPolicy] (HFR-21, Section 4.5, Section 4.7).
 */
class UrlPolicyTest {

    @Test
    fun evaluate_allowsHttpsAndHttp() {
        val allowedCases = listOf(
            "https://wikipedia.org",
            "https://www.youtube.com/tv",
            "http://example.com/page?query=1",
            "HTTP://EXAMPLE.COM",
            "https://192.168.1.1:8080/dashboard"
        )

        for (url in allowedCases) {
            val result = UrlPolicy.evaluate(url)
            assertEquals("Expected Allow for $url", UrlPolicyResult.Allow, result)
        }
    }

    @Test
    fun evaluate_allowsAboutBlank() {
        assertEquals(UrlPolicyResult.Allow, UrlPolicy.evaluate("about:blank"))
        assertEquals(UrlPolicyResult.Allow, UrlPolicy.evaluate("ABOUT:BLANK"))
    }

    @Test
    fun evaluate_allowsInternalLocalAssets() {
        assertEquals(
            UrlPolicyResult.Allow,
            UrlPolicy.evaluate("file:///android_asset/error.html")
        )
        assertEquals(
            UrlPolicyResult.Allow,
            UrlPolicy.evaluate("file:///android_asset/ssl.html")
        )
    }

    @Test
    fun evaluate_handlesInternalActionSchemes() {
        val internalCases = listOf(
            "tvbrowse-internal://retry" to InternalAction.RETRY,
            "tvbrowse-internal://retry/" to InternalAction.RETRY,
            "tvbrowse-internal://home" to InternalAction.HOME,
            "tvbrowse-internal://back" to InternalAction.BACK,
            "tvbrowse-internal://proceed" to InternalAction.PROCEED,
            "tvbrowse-internal://unknown-command" to InternalAction.UNKNOWN
        )

        for ((url, expectedAction) in internalCases) {
            val result = UrlPolicy.evaluate(url)
            assertTrue("Expected Internal for $url", result is UrlPolicyResult.Internal)
            assertEquals(expectedAction, (result as UrlPolicyResult.Internal).action)
        }
    }

    @Test
    fun evaluate_blocksDangerousSchemes() {
        val blockedCases = listOf(
            "javascript:alert(1)",
            "JAVASCRIPT:void(0);",
            "file:///sdcard/Download/malicious.apk",
            "intent://scan/#Intent;scheme=zxing;package=com.google.zxing.client.android;end",
            "data:text/html,<h1>PWNED</h1>",
            "content://com.android.providers.downloads/1",
            "chrome://version",
            "about:flags",
            "ftp://ftp.example.com/file.zip"
        )

        for (url in blockedCases) {
            val result = UrlPolicy.evaluate(url)
            assertTrue("Expected Block for $url", result is UrlPolicyResult.Block)
        }
    }

    @Test
    fun evaluate_identifiesUnsupportedSchemes() {
        val unsupportedCases = listOf(
            "mailto:support@example.com" to "mailto",
            "tel:+1234567890" to "tel",
            "sms:12345" to "sms",
            "market://details?id=com.sesbyte.sesnet" to "market",
            "geo:37.7749,-122.4194" to "geo"
        )

        for ((url, expectedScheme) in unsupportedCases) {
            val result = UrlPolicy.evaluate(url)
            assertTrue("Expected Unsupported for $url", result is UrlPolicyResult.Unsupported)
            val unsupported = result as UrlPolicyResult.Unsupported
            assertEquals(expectedScheme, unsupported.scheme)
            assertTrue(unsupported.message.isNotEmpty())
        }
    }

    @Test
    fun evaluate_blocksEmptyOrNullUrl() {
        assertTrue(UrlPolicy.evaluate(null) is UrlPolicyResult.Block)
        assertTrue(UrlPolicy.evaluate("") is UrlPolicyResult.Block)
        assertTrue(UrlPolicy.evaluate("   ") is UrlPolicyResult.Block)
    }
}
