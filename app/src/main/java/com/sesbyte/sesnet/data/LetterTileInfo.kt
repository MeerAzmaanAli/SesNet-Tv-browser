package com.sesbyte.sesnet.data

/**
 * Visual attributes for a Quick Access letter fallback tile (FR-07, D-013).
 *
 * Used when a site favicon is unavailable or pending download.
 *
 * @param letter Single uppercase character to render in tile badge.
 * @param colorHex 6-digit hex color code (#RRGGBB) deterministically assigned from origin hash.
 */
data class LetterTileInfo(
    val letter: String,
    val colorHex: String
)
