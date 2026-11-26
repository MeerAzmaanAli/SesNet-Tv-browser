package com.sesbyte.sesnet.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [ErrorPageRenderer] (HFR-04, HFR-05, HFR-46, Section 4.7).
 */
class ErrorPageRendererTest {

    private val sampleErrorTemplate = """
        <!DOCTYPE html>
        <html>
        <head><title>{{TITLE}}</title></head>
        <body>
            <h1>{{TITLE}}</h1>
            <p>{{MESSAGE}}</p>
            <span class="url">{{URL}}</span>
            <a href="tvbrowse-internal://retry">Retry</a>
            <a href="tvbrowse-internal://home">Home</a>
        </body>
        </html>
    """.trimIndent()

    private val sampleSslTemplate = """
        <!DOCTYPE html>
        <html>
        <head><title>{{TITLE}}</title></head>
        <body>
            <h1>{{TITLE}}</h1>
            <p>{{MESSAGE}}</p>
            <span class="url">{{URL}}</span>
            <div class="clock">{{CLOCK_HINT}}</div>
            <a href="tvbrowse-internal://back">Back</a>
            <a href="tvbrowse-internal://proceed">Proceed</a>
        </body>
        </html>
    """.trimIndent()

    @Test
    fun renderErrorPage_substitutesPlaceholdersAndSanitizesInput() {
        val result = ErrorPageRenderer.renderErrorPage(
            template = sampleErrorTemplate,
            title = "Connection Failed",
            message = "Server returned error <500> & crashed",
            failingUrl = "https://example.com/test?a=1&b=2"
        )

        assertTrue(result.contains("<h1>Connection Failed</h1>"))
        assertTrue(result.contains("Server returned error &lt;500&gt; &amp; crashed"))
        assertTrue(result.contains("https://example.com/test?a=1&amp;b=2"))
        assertFalse(result.contains("{{TITLE}}"))
        assertFalse(result.contains("{{MESSAGE}}"))
        assertFalse(result.contains("{{URL}}"))
    }

    @Test
    fun renderSslErrorPage_substitutesClockHintAndSslDetails() {
        val result = ErrorPageRenderer.renderSslErrorPage(
            template = sampleSslTemplate,
            title = "Security Warning",
            message = "Certificate expired",
            failingUrl = "https://badssl.com",
            clockHint = "Check device clock."
        )

        assertTrue(result.contains("<h1>Security Warning</h1>"))
        assertTrue(result.contains("Certificate expired"))
        assertTrue(result.contains("https://badssl.com"))
        assertTrue(result.contains("Check device clock."))
        assertFalse(result.contains("{{CLOCK_HINT}}"))
    }

    @Test
    fun renderErrorPage_usesSensibleDefaultsWhenBlank() {
        val result = ErrorPageRenderer.renderErrorPage(
            template = sampleErrorTemplate,
            title = "",
            message = "",
            failingUrl = ""
        )

        assertTrue(result.contains("Unable to load page"))
        assertFalse(result.contains("{{TITLE}}"))
        assertFalse(result.contains("{{MESSAGE}}"))
    }

    @Test
    fun escapeHtml_escapesDangerousCharacters() {
        val unescaped = "<script>alert('XSS & \"test\"')</script>"
        val escaped = ErrorPageRenderer.escapeHtml(unescaped)

        assertEquals("&lt;script&gt;alert(&#x27;XSS &amp; &quot;test&quot;&#x27;)&lt;/script&gt;", escaped)
    }
}
