package com.sesbyte.sesnet.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for TileRules (title validation, duplicate origin, 24 soft cap, seed tiles) (HFR-30, HFR-01).
 */
class TileRulesTest {

    @Test
    fun validTile_passesValidation() {
        val result = TileRules.validate(
            title = "GitHub",
            rawUrl = "https://github.com",
            existingTiles = emptyList()
        )
        assertEquals(TileRules.ValidationResult.Valid, result)
    }

    @Test
    fun titleValidation_rejectsEmptyOrTooLong() {
        // Empty title
        val emptyResult = TileRules.validate(
            title = "   ",
            rawUrl = "https://github.com",
            existingTiles = emptyList()
        )
        assertTrue(emptyResult is TileRules.ValidationResult.InvalidTitle)

        // Title exceeding 50 chars
        val longTitle = "A".repeat(51)
        val longResult = TileRules.validate(
            title = longTitle,
            rawUrl = "https://github.com",
            existingTiles = emptyList()
        )
        assertTrue(longResult is TileRules.ValidationResult.InvalidTitle)

        // Exactly 50 chars passes
        val exact50 = "A".repeat(50)
        val exactResult = TileRules.validate(
            title = exact50,
            rawUrl = "https://github.com",
            existingTiles = emptyList()
        )
        assertEquals(TileRules.ValidationResult.Valid, exactResult)
    }

    @Test
    fun urlValidation_rejectsSearchAndBlockedSchemes() {
        // Search query instead of URL
        val searchResult = TileRules.validate(
            title = "Search",
            rawUrl = "just a search query",
            existingTiles = emptyList()
        )
        assertTrue(searchResult is TileRules.ValidationResult.InvalidUrl)

        // Malicious javascript: scheme
        val jsResult = TileRules.validate(
            title = "XSS",
            rawUrl = "javascript:alert(1)",
            existingTiles = emptyList()
        )
        assertTrue(jsResult is TileRules.ValidationResult.InvalidUrl)
    }

    @Test
    fun duplicateOrigin_detected() {
        val existing = listOf(
            QuickAccessItem("id-1", "Google", "https://www.google.com", "https://www.google.com", 0L)
        )

        // Adding another Google URL with same origin
        val duplicateResult = TileRules.validate(
            title = "Google Search",
            rawUrl = "https://www.google.com/doodles",
            existingTiles = existing
        )
        assertTrue(duplicateResult is TileRules.ValidationResult.DuplicateOrigin)
        assertEquals("id-1", (duplicateResult as TileRules.ValidationResult.DuplicateOrigin).existingTile.id)

        // Editing self with same origin is allowed
        val editSelfResult = TileRules.validate(
            title = "Google Updated",
            rawUrl = "https://www.google.com/imghp",
            existingTiles = existing,
            editingTileId = "id-1"
        )
        assertEquals(TileRules.ValidationResult.Valid, editSelfResult)
    }

    @Test
    fun softCap24_enforcedForNewTiles() {
        val twentyFourTiles = (1..24).map { index ->
            QuickAccessItem(
                id = "tile-$index",
                title = "Site $index",
                url = "https://site$index.org",
                origin = "https://site$index.org",
                createdAt = index.toLong()
            )
        }

        // 25th tile triggers soft cap reached
        val capResult = TileRules.validate(
            title = "Tile 25",
            rawUrl = "https://site25.org",
            existingTiles = twentyFourTiles
        )
        assertTrue(capResult is TileRules.ValidationResult.SoftCapReached)
        assertEquals(24, (capResult as TileRules.ValidationResult.SoftCapReached).currentCount)

        // Editing an existing tile when 24 tiles exist is allowed
        val editResult = TileRules.validate(
            title = "Tile 1 Edited",
            rawUrl = "https://site1.org/new",
            existingTiles = twentyFourTiles,
            editingTileId = "tile-1"
        )
        assertEquals(TileRules.ValidationResult.Valid, editResult)
    }

    @Test
    fun seedTiles_containsFiveStandardMockupTiles() {
        val seeds = TileRules.createSeedTiles(1000L)
        assertEquals("Must contain exactly 5 seed tiles (HFR-01)", 5, seeds.size)

        val titles = seeds.map { it.title }
        assertTrue(titles.contains("YouTube"))
        assertTrue(titles.contains("Netflix"))
        assertTrue(titles.contains("Google"))
        assertTrue(titles.contains("Wikipedia"))
        assertTrue(titles.contains("Reddit"))

        // Ensure distinct origins
        val origins = seeds.map { it.origin }.toSet()
        assertEquals(5, origins.size)
    }
}
