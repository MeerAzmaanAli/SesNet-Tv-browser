package com.sesbyte.sesnet.data

import com.sesbyte.sesnet.domain.MigrationChain
import com.sesbyte.sesnet.domain.Settings
import com.sesbyte.sesnet.domain.SettingsMigration
import com.sesbyte.sesnet.domain.SiteCompatibilityProfile
import com.sesbyte.sesnet.domain.SiteSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Default implementation of [SettingsRepository] managing global and per-site settings (FR-17 to FR-20).
 *
 * Backed by [AppPreferencesStore] with automatic schema migration via [MigrationChain].
 */
class DefaultSettingsRepository(
    private val store: AppPreferencesStore,
    private val scope: CoroutineScope,
    private val migrationChain: MigrationChain = MigrationChain(
        targetVersion = 1,
        migrations = listOf(SettingsMigration())
    ),
    private val json: Json = Json { ignoreUnknownKeys = true }
) : SettingsRepository {

    private val _settings = MutableStateFlow(Settings())
    override val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _siteSettings = MutableStateFlow<Map<String, SiteSettings>>(emptyMap())
    override val siteSettings: StateFlow<Map<String, SiteSettings>> = _siteSettings.asStateFlow()

    init {
        loadSettings()
        loadSiteSettings()
        scope.launch {
            val raw = store.observeString(AppPreferencesStore.KEY_SETTINGS).first()
            if (!raw.isNullOrBlank()) {
                try {
                    val upgraded = migrationChain.migrate(raw)
                    _settings.value = json.decodeFromString<Settings>(upgraded)
                } catch (_: Exception) {}
            }
        }
        scope.launch {
            val raw = store.observeString(AppPreferencesStore.KEY_SITE_SETTINGS).first()
            if (!raw.isNullOrBlank()) {
                try {
                    _siteSettings.value = json.decodeFromString<Map<String, SiteSettings>>(raw)
                } catch (_: Exception) {}
            }
        }
    }

    private fun loadSettings() {
        val raw = store.getString(AppPreferencesStore.KEY_SETTINGS)
        if (!raw.isNullOrBlank()) {
            try {
                val upgraded = migrationChain.migrate(raw)
                _settings.value = json.decodeFromString<Settings>(upgraded)
            } catch (_: Exception) {
                _settings.value = Settings()
            }
        }
    }

    private fun loadSiteSettings() {
        val raw = store.getString(AppPreferencesStore.KEY_SITE_SETTINGS)
        if (!raw.isNullOrBlank()) {
            try {
                _siteSettings.value = json.decodeFromString<Map<String, SiteSettings>>(raw)
            } catch (_: Exception) {
                _siteSettings.value = emptyMap()
            }
        }
    }

    override suspend fun updateSettings(transform: (Settings) -> Settings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        scope.launch {
            val serialized = json.encodeToString(updated)
            store.putString(AppPreferencesStore.KEY_SETTINGS, serialized)
        }
    }

    override suspend fun updateSiteSettings(
        origin: String,
        transform: (SiteSettings) -> SiteSettings
    ) {
        val canonicalOrigin = SiteCompatibilityProfile.extractOrigin(origin) ?: origin
        val current = _siteSettings.value[canonicalOrigin]
            ?: SiteCompatibilityProfile.getBuiltinProfile(canonicalOrigin)
        val updated = transform(current)

        val newMap = _siteSettings.value + (canonicalOrigin to updated)
        _siteSettings.value = newMap
        scope.launch {
            val serialized = json.encodeToString(newMap)
            store.putString(AppPreferencesStore.KEY_SITE_SETTINGS, serialized)
        }
    }

    override suspend fun clearSiteSettings(origin: String) {
        val canonicalOrigin = SiteCompatibilityProfile.extractOrigin(origin) ?: origin
        val newMap = _siteSettings.value - canonicalOrigin
        _siteSettings.value = newMap
        scope.launch {
            val serialized = json.encodeToString(newMap)
            store.putString(AppPreferencesStore.KEY_SITE_SETTINGS, serialized)
        }
    }

    override suspend fun clearAllSiteSettings() {
        _siteSettings.value = emptyMap()
        scope.launch {
            val serialized = json.encodeToString(emptyMap<String, SiteSettings>())
            store.putString(AppPreferencesStore.KEY_SITE_SETTINGS, serialized)
        }
    }

    override fun getEffectiveSiteSettings(origin: String): SiteSettings {
        val canonicalOrigin = SiteCompatibilityProfile.extractOrigin(origin) ?: origin
        val userOverride = _siteSettings.value[canonicalOrigin]
        return SiteCompatibilityProfile.resolveEffectiveSettings(canonicalOrigin, userOverride)
    }

    override suspend fun flush() {
        store.flush()
    }
}
