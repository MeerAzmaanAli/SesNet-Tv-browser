package com.sesbyte.sesnet.performance

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Unit tests verifying Baseline Profile rules coverage for startup and critical paths (NFR-P3).
 */
class BaselineProfileRulesTest {

    @Test
    fun baselineProfile_existsAndIsNonEmpty() {
        val file = File("src/main/baseline-prof.txt")
        assertTrue("baseline-prof.txt must exist at src/main/baseline-prof.txt", file.exists())
        assertTrue("baseline-prof.txt must not be empty", file.length() > 0)

        val content = file.readText()
        assertTrue("Must cover MainActivity", content.contains("MainActivity"))
        assertTrue("Must cover TVBrowseApplication", content.contains("TVBrowseApplication"))
        assertTrue("Must cover HomeScreen", content.contains("HomeScreen"))
        assertTrue("Must cover TvTile", content.contains("TvTile"))
        assertTrue("Must cover TvFocusModifier", content.contains("TvFocusModifier"))
        assertTrue("Must cover CursorEngine", content.contains("CursorEngine"))
        assertTrue("Must cover KeyRouter", content.contains("KeyRouter"))
        assertTrue("Must cover WebViewHolder", content.contains("WebViewHolder"))
        assertTrue("Must cover AppPreferencesStore", content.contains("AppPreferencesStore"))
    }
}
