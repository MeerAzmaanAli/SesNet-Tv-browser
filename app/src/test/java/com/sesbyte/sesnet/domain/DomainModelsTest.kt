package com.sesbyte.sesnet.domain

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for domain models (Section 4.4, 4.6, Rule 3, Rule 4).
 * Written test-first before model implementations.
 */
class DomainModelsTest {

    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
    }

    @Test
    fun quickAccessItem_serializationRoundtrip() {
        val original = QuickAccessItem(
            id = "uuid-1234",
            title = "YouTube",
            url = "https://www.youtube.com",
            origin = "https://www.youtube.com",
            createdAt = 1700000000000L
        )

        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<QuickAccessItem>(serialized)

        assertEquals(original, deserialized)
        assertEquals("YouTube", deserialized.title)
        assertEquals("https://www.youtube.com", deserialized.origin)
    }

    @Test
    fun siteSettings_defaultsAndSerialization() {
        val original = SiteSettings(
            userAgentMode = UserAgentMode.TV,
            zoomPercent = 125
        )

        val serialized = json.encodeToString(original)
        val deserialized = json.decodeFromString<SiteSettings>(serialized)

        assertEquals(original, deserialized)
        assertEquals(UserAgentMode.TV, deserialized.userAgentMode)
        assertEquals(125, deserialized.zoomPercent)
    }

    @Test
    fun settings_defaultsAndSerialization() {
        val defaults = Settings()

        assertEquals(1, defaults.schemaVersion)
        assertEquals(SearchEngine.DUCK_DUCK_GO, defaults.searchEngine)
        assertEquals(CursorSize.MEDIUM, defaults.cursorSize)
        assertEquals(3, defaults.cursorSpeed)
        assertEquals(CursorColor.DEFAULT, defaults.cursorColor)
        assertTrue(defaults.accelerationOn)
        assertEquals(10, defaults.overlayTimeoutSec)
        assertEquals(100, defaults.defaultZoom)
        assertTrue(defaults.thirdPartyCookies)
        assertFalse(defaults.clearOnExit)
        assertFalse(defaults.reduceMotion)
        assertFalse(defaults.highContrast)
        assertEquals("POINTER", defaults.defaultMode)
        assertFalse(defaults.firstRunHintShown)
        assertFalse(defaults.pendingClear)

        val serialized = json.encodeToString(defaults)
        val deserialized = json.decodeFromString<Settings>(serialized)

        assertEquals(defaults, deserialized)
        assertEquals(SearchEngine.DUCK_DUCK_GO, deserialized.searchEngine)
    }

    @Test
    fun sessionState_defaultsAndSerialization() {
        val emptyState = SessionState()
        assertNull(emptyState.lastUrl)
        assertEquals("POINTER", emptyState.mode)
        assertEquals(100, emptyState.zoom)
        assertEquals(0L, emptyState.savedAt)

        val activeState = SessionState(
            lastUrl = "https://en.wikipedia.org",
            mode = "FOCUS",
            zoom = 150,
            savedAt = 1710000000000L
        )

        val serialized = json.encodeToString(activeState)
        val deserialized = json.decodeFromString<SessionState>(serialized)

        assertEquals(activeState, deserialized)
        assertEquals("https://en.wikipedia.org", deserialized.lastUrl)
        assertEquals("FOCUS", deserialized.mode)
        assertEquals(150, deserialized.zoom)
    }

    @Test
    fun userAgentMode_enumValues() {
        assertEquals(4, UserAgentMode.values().size)
        assertTrue(UserAgentMode.values().contains(UserAgentMode.AUTO))
        assertTrue(UserAgentMode.values().contains(UserAgentMode.TV))
        assertTrue(UserAgentMode.values().contains(UserAgentMode.DESKTOP))
        assertTrue(UserAgentMode.values().contains(UserAgentMode.MOBILE))
    }
}
