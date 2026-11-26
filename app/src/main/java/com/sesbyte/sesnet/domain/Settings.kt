package com.sesbyte.sesnet.domain

import kotlinx.serialization.Serializable

/**
 * Global user preferences and configuration model (Section 4.6, FR-20).
 * Persisted as JSON in Preferences DataStore (D-005).
 *
 * @param schemaVersion Monotonic schema version for data migrations (HFR-32).
 * @param searchEngine Default search engine (FR-19).
 * @param cursorSize Visual size of the virtual cursor (NFR-A5).
 * @param cursorSpeed Speed multiplier level (1 to 5, default 3).
 * @param cursorColor Contrast color mode of the cursor.
 * @param accelerationOn Whether ease-out velocity ramping is enabled.
 * @param overlayTimeoutSec Auto-dismiss timeout for overlay toolbar in seconds (0 = off).
 * @param defaultZoom Default viewport zoom percentage (HFR-28).
 * @param thirdPartyCookies Whether third-party cookies are accepted (HFR-26).
 * @param clearOnExit Whether cookies and web cache are cleared when closing the app (FR-16).
 * @param reduceMotion Whether UI animations are eliminated (NFR-A4).
 * @param highContrast High contrast token theme mode (NFR-A3).
 * @param defaultMode Default browser navigation mode ("POINTER" or "FOCUS", D-014).
 * @param firstRunHintShown Whether the two-mode introductory hint was displayed (NFR-U1).
 * @param pendingClear Flag indicating that clear-on-exit cleanup is pending across restarts.
 */
@Serializable
data class Settings(
    val schemaVersion: Int = 1,
    val searchEngine: SearchEngine = SearchEngine.DUCK_DUCK_GO,
    val cursorSize: CursorSize = CursorSize.MEDIUM,
    val cursorSpeed: Int = 3,
    val cursorColor: CursorColor = CursorColor.DEFAULT,
    val accelerationOn: Boolean = true,
    val overlayTimeoutSec: Int = 10,
    val defaultZoom: Int = 100,
    val thirdPartyCookies: Boolean = true,
    val clearOnExit: Boolean = false,
    val reduceMotion: Boolean = false,
    val highContrast: Boolean = false,
    val defaultMode: String = "POINTER",
    val firstRunHintShown: Boolean = false,
    val pendingClear: Boolean = false
)
