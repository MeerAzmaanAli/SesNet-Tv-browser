package com.sesbyte.sesnet.data

import com.sesbyte.sesnet.domain.Settings
import com.sesbyte.sesnet.domain.SiteSettings
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository for global user settings and per-origin site configuration (FR-17 to FR-20, Section 4.5).
 */
interface SettingsRepository {

    /**
     * Observable stream of global browser preferences.
     */
    val settings: StateFlow<Settings>

    /**
     * Observable map of per-origin user configuration overrides.
     */
    val siteSettings: StateFlow<Map<String, SiteSettings>>

    /**
     * Atomically updates global settings using [transform].
     */
    suspend fun updateSettings(transform: (Settings) -> Settings)

    /**
     * Atomically updates or inserts [SiteSettings] for the given [origin].
     */
    suspend fun updateSiteSettings(origin: String, transform: (SiteSettings) -> SiteSettings)

    /**
     * Clears user-defined [SiteSettings] for a specific [origin].
     */
    suspend fun clearSiteSettings(origin: String)

    /**
     * Clears all per-origin site configuration overrides.
     */
    suspend fun clearAllSiteSettings()

    /**
     * Returns effective settings for [origin], combining user override with built-in defaults.
     */
    fun getEffectiveSiteSettings(origin: String): SiteSettings

    /**
     * Flushes pending debounced settings writes immediately to disk.
     */
    suspend fun flush()
}
