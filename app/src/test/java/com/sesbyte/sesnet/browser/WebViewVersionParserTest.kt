package com.sesbyte.sesnet.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [WebViewVersionParser] and [WebViewCompatibilityChecker] (HFR-35, D-018).
 */
class WebViewVersionParserTest {

    @Test
    fun parseMajorVersion_extractsNumericMajorBeforeFirstDot() {
        assertEquals(120, WebViewVersionParser.parseMajorVersion("120.0.6099.144"))
        assertEquals(110, WebViewVersionParser.parseMajorVersion("110.0.5481.153"))
        assertEquals(100, WebViewVersionParser.parseMajorVersion("100.0.4896.127"))
        assertEquals(99, WebViewVersionParser.parseMajorVersion("99.0.4844.88"))
        assertEquals(83, WebViewVersionParser.parseMajorVersion("83.0.4103.106"))
        assertEquals(0, WebViewVersionParser.parseMajorVersion(null))
        assertEquals(0, WebViewVersionParser.parseMajorVersion(""))
        assertEquals(0, WebViewVersionParser.parseMajorVersion("abc"))
    }

    @Test
    fun evaluate_returnsCompatibleWhenAtOrAboveThreshold() {
        val modern = WebViewVersionParser.evaluate("120.0.6099.144", "com.google.android.webview")
        assertTrue(modern is WebViewStatus.Compatible)
        modern as WebViewStatus.Compatible
        assertEquals(120, modern.majorVersion)
        assertEquals("com.google.android.webview", modern.packageName)

        val threshold = WebViewVersionParser.evaluate("100.0.4896.127", "com.android.webview")
        assertTrue(threshold is WebViewStatus.Compatible)
        threshold as WebViewStatus.Compatible
        assertEquals(100, threshold.majorVersion)
    }

    @Test
    fun evaluate_returnsOutdatedWhenBelowThreshold() {
        val outdated = WebViewVersionParser.evaluate("99.0.4844.88", "com.google.android.webview")
        assertTrue(outdated is WebViewStatus.Outdated)
        outdated as WebViewStatus.Outdated
        assertEquals(99, outdated.majorVersion)
        assertEquals("99.0.4844.88", outdated.versionName)
    }

    @Test
    fun evaluate_returnsMissingWhenVersionEmptyOrZero() {
        assertTrue(WebViewVersionParser.evaluate(null) is WebViewStatus.Missing)
        assertTrue(WebViewVersionParser.evaluate("") is WebViewStatus.Missing)
        assertTrue(WebViewVersionParser.evaluate("0.0.0") is WebViewStatus.Missing)
        assertTrue(WebViewVersionParser.evaluate("invalid") is WebViewStatus.Missing)
    }

    @Test
    fun compatibilityChecker_reportsMissingWhenProviderReturnsNull() {
        val checker = WebViewCompatibilityChecker(packageProvider = { null })
        val status = checker.check()
        assertTrue(status is WebViewStatus.Missing)
    }
}
