package com.sesbyte.sesnet.platform

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for [NativeAppClassifier] (FR-24, D-017).
 */
class NativeAppClassifierTest {

    @Test
    fun classify_netflixUrls_returnsNetflix() {
        assertEquals(
            NativeAppClassifier.TargetService.NETFLIX,
            NativeAppClassifier.classify("https://www.netflix.com/browse")
        )
        assertEquals(
            NativeAppClassifier.TargetService.NETFLIX,
            NativeAppClassifier.classify("https://netflix.com/title/12345")
        )
    }

    @Test
    fun classify_youtubeUrls_returnsYouTube() {
        assertEquals(
            NativeAppClassifier.TargetService.YOUTUBE,
            NativeAppClassifier.classify("https://www.youtube.com/tv")
        )
        assertEquals(
            NativeAppClassifier.TargetService.YOUTUBE,
            NativeAppClassifier.classify("https://youtube.com/watch?v=abc")
        )
        assertEquals(
            NativeAppClassifier.TargetService.YOUTUBE,
            NativeAppClassifier.classify("https://youtu.be/abc")
        )
    }

    @Test
    fun classify_otherUrls_returnsNone() {
        assertEquals(
            NativeAppClassifier.TargetService.NONE,
            NativeAppClassifier.classify("https://en.wikipedia.org")
        )
        assertEquals(
            NativeAppClassifier.TargetService.NONE,
            NativeAppClassifier.classify("https://duckduckgo.com")
        )
        assertEquals(
            NativeAppClassifier.TargetService.NONE,
            NativeAppClassifier.classify("")
        )
    }
}
