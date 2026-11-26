package com.sesbyte.sesnet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Unit tests for SiteCompatibilityProfile table, origin resolution, and user overrides (HFR-43).
 */
class SiteCompatibilityProfileTest {

    @Test
    fun youtube_resolvesTvMode() {
        val exactProfile = SiteCompatibilityProfile.getBuiltinProfile("https://www.youtube.com/watch?v=123")
        assertEquals(UserAgentMode.TV, exactProfile.userAgentMode)
        assertEquals(100, exactProfile.zoomPercent)

        val tvSubdomain = SiteCompatibilityProfile.getBuiltinProfile("https://tv.youtube.com")
        assertEquals(UserAgentMode.TV, tvSubdomain.userAgentMode)

        val rawDomain = SiteCompatibilityProfile.getBuiltinProfile("youtube.com")
        assertEquals(UserAgentMode.TV, rawDomain.userAgentMode)
    }

    @Test
    fun wikipedia_resolvesZoom120() {
        val enWiki = SiteCompatibilityProfile.getBuiltinProfile("https://en.wikipedia.org/wiki/Television")
        assertEquals(UserAgentMode.AUTO, enWiki.userAgentMode)
        assertEquals(120, enWiki.zoomPercent)

        val baseWiki = SiteCompatibilityProfile.getBuiltinProfile("https://wikipedia.org")
        assertEquals(120, baseWiki.zoomPercent)
    }

    @Test
    fun reddit_resolvesDesktopMode() {
        val profile = SiteCompatibilityProfile.getBuiltinProfile("https://old.reddit.com/r/androidtv")
        assertEquals(UserAgentMode.DESKTOP, profile.userAgentMode)
        assertEquals(100, profile.zoomPercent)
    }

    @Test
    fun unknownSite_returnsDefaultFallback() {
        val unknown = SiteCompatibilityProfile.getBuiltinProfile("https://example.com/test")
        assertEquals(UserAgentMode.AUTO, unknown.userAgentMode)
        assertEquals(100, unknown.zoomPercent)
    }

    @Test
    fun userOverride_takesPrecedenceOverBuiltinProfile() {
        val customOverride = SiteSettings(
            userAgentMode = UserAgentMode.MOBILE,
            zoomPercent = 150
        )

        // YouTube normally defaults to TV, but userOverride forces MOBILE and 150% zoom
        val effective = SiteCompatibilityProfile.resolveEffectiveSettings(
            urlOrOrigin = "https://www.youtube.com",
            userOverride = customOverride
        )

        assertEquals(UserAgentMode.MOBILE, effective.userAgentMode)
        assertEquals(150, effective.zoomPercent)
    }

    @Test
    fun nullOverride_fallsBackToBuiltinProfile() {
        val effective = SiteCompatibilityProfile.resolveEffectiveSettings(
            urlOrOrigin = "https://en.wikipedia.org",
            userOverride = null
        )

        assertEquals(120, effective.zoomPercent)
        assertEquals(UserAgentMode.AUTO, effective.userAgentMode)
    }

    @Test
    fun extractHost_handlesVariousUrlFormats() {
        assertEquals("google.com", SiteCompatibilityProfile.extractHost("https://google.com"))
        assertEquals("www.youtube.com", SiteCompatibilityProfile.extractHost("http://www.youtube.com:8080/path?q=1"))
        assertEquals("localhost", SiteCompatibilityProfile.extractHost("localhost:3000/dashboard"))
        assertEquals("192.168.1.1", SiteCompatibilityProfile.extractHost("http://192.168.1.1:8443/#section"))
        assertNull(SiteCompatibilityProfile.extractHost(""))
        assertNull(SiteCompatibilityProfile.extractHost("   "))
    }

    @Test
    fun extractOrigin_constructsCanonicalOrigin() {
        assertEquals("https://google.com", SiteCompatibilityProfile.extractOrigin("https://google.com/search?q=tv"))
        assertEquals("http://localhost:3000", SiteCompatibilityProfile.extractOrigin("http://localhost:3000/app"))
        assertEquals("https://reddit.com", SiteCompatibilityProfile.extractOrigin("reddit.com/r/all"))
        assertNull(SiteCompatibilityProfile.extractOrigin(""))
    }
}
