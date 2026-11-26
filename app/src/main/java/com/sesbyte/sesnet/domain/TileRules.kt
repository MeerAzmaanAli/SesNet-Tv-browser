package com.sesbyte.sesnet.domain

/**
 * Business rules and hygiene validation for Quick Access tiles (HFR-30, HFR-01).
 *
 * Rules:
 * 1. Title length: 1 to 50 characters, non-blank.
 * 2. URL validation: Must resolve to a valid HTTP or HTTPS web URL.
 * 3. Duplicate origin detection: Offers to update or flags when a tile with the same origin exists.
 * 4. Soft cap: Soft limit of 24 tiles on the Home screen.
 * 5. Mockup seed tiles: 5 pre-filled tiles on first run (HFR-01).
 */
object TileRules {

    const val MAX_TITLE_LENGTH = 50
    const val SOFT_CAP_TILES = 24

    /**
     * Validation outcome representing either success, a validation failure, or a soft cap warning.
     */
    sealed interface ValidationResult {
        object Valid : ValidationResult
        data class DuplicateOrigin(val existingTile: QuickAccessItem) : ValidationResult
        data class InvalidTitle(val reason: String) : ValidationResult
        data class InvalidUrl(val reason: String) : ValidationResult
        data class SoftCapReached(val currentCount: Int) : ValidationResult
    }

    /**
     * Validates a tile before addition or edit.
     *
     * @param title User-entered title.
     * @param rawUrl User-entered URL.
     * @param existingTiles Current list of tiles.
     * @param editingTileId ID of the tile being edited (if any), to exclude self from duplicate check.
     * @return [ValidationResult] indicating validity or specific reason for rejection/warning.
     */
    fun validate(
        title: String,
        rawUrl: String,
        existingTiles: List<QuickAccessItem>,
        editingTileId: String? = null
    ): ValidationResult {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) {
            return ValidationResult.InvalidTitle("Title cannot be empty")
        }
        if (trimmedTitle.length > MAX_TITLE_LENGTH) {
            return ValidationResult.InvalidTitle("Title cannot exceed $MAX_TITLE_LENGTH characters")
        }

        val resolved = UrlResolver.resolve(rawUrl)
        val validUrl = when (resolved) {
            is UrlResolution.Url -> resolved.url
            is UrlResolution.Search, is UrlResolution.Blocked -> {
                return ValidationResult.InvalidUrl("Input does not resolve to a valid web URL")
            }
        }

        val origin = SiteCompatibilityProfile.extractOrigin(validUrl)
            ?: return ValidationResult.InvalidUrl("Could not extract valid origin from URL")

        // 1. Duplicate origin detection (HFR-30)
        val duplicate = existingTiles.firstOrNull {
            it.id != editingTileId && it.origin.equals(origin, ignoreCase = true)
        }
        if (duplicate != null) {
            return ValidationResult.DuplicateOrigin(duplicate)
        }

        // 2. Soft cap check (new additions only)
        if (editingTileId == null && existingTiles.size >= SOFT_CAP_TILES) {
            return ValidationResult.SoftCapReached(existingTiles.size)
        }

        return ValidationResult.Valid
    }

    /**
     * Factory for initial mockup tiles (HFR-01: YouTube, Netflix, Google, Wikipedia, Reddit).
     */
    fun createSeedTiles(now: Long = 0L): List<QuickAccessItem> {
        return listOf(
            QuickAccessItem(
                id = "seed-youtube",
                title = "YouTube",
                url = "https://www.youtube.com",
                origin = "https://www.youtube.com",
                createdAt = now
            ),
            QuickAccessItem(
                id = "seed-netflix",
                title = "Netflix",
                url = "https://www.netflix.com",
                origin = "https://www.netflix.com",
                createdAt = now + 1
            ),
            QuickAccessItem(
                id = "seed-google",
                title = "Google",
                url = "https://www.google.com",
                origin = "https://www.google.com",
                createdAt = now + 2
            ),
            QuickAccessItem(
                id = "seed-wikipedia",
                title = "Wikipedia",
                url = "https://en.wikipedia.org",
                origin = "https://en.wikipedia.org",
                createdAt = now + 3
            ),
            QuickAccessItem(
                id = "seed-reddit",
                title = "Reddit",
                url = "https://www.reddit.com",
                origin = "https://www.reddit.com",
                createdAt = now + 4
            )
        )
    }
}
