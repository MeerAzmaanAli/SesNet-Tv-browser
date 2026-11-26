package com.sesbyte.sesnet.app

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit tests for [ViewIntentResolver] (FR-22).
 */
class ViewIntentResolverTest {

    @Test
    fun extractUrl_withValidHttpsViewIntent_returnsResolvedUrl() {
        val url = ViewIntentResolver.extractUrl(Intent.ACTION_VIEW, "https://en.wikipedia.org/wiki/Android_TV")

        assertEquals("https://en.wikipedia.org/wiki/Android_TV", url)
    }

    @Test
    fun extractUrl_withHttpViewIntent_returnsResolvedUrl() {
        val url = ViewIntentResolver.extractUrl(Intent.ACTION_VIEW, "http://example.com")

        assertEquals("http://example.com", url)
    }

    @Test
    fun extractUrl_withNonViewAction_returnsNull() {
        val url = ViewIntentResolver.extractUrl(Intent.ACTION_MAIN, "https://example.com")

        assertNull(url)
    }

    @Test
    fun extractUrl_withBlockedScheme_returnsNull() {
        val url = ViewIntentResolver.extractUrl(Intent.ACTION_VIEW, "javascript:alert(1)")

        assertNull(url)
    }

    @Test
    fun extractUrl_withNullIntent_returnsNull() {
        assertNull(ViewIntentResolver.extractUrl(null as Intent?))
        assertNull(ViewIntentResolver.extractUrl(Intent.ACTION_VIEW, null))
    }
}

