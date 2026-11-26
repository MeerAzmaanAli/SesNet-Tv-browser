package com.sesbyte.sesnet.data

import com.sesbyte.sesnet.domain.QuickAccessItem
import com.sesbyte.sesnet.domain.SiteCompatibilityProfile
import com.sesbyte.sesnet.domain.TileRules
import com.sesbyte.sesnet.domain.UrlResolution
import com.sesbyte.sesnet.domain.UrlResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * In-memory source of truth repository for Quick Access tiles (FR-03 to FR-06, HFR-01, HFR-30).
 *
 * Features:
 * - Pre-fills 5 mockup tiles on first run (YouTube, Netflix, Google, Wikipedia, Reddit).
 * - Enforces title length, URL normalization, duplicate origin detection, and 24 soft cap.
 * - In-memory updates are synchronous and reflected instantly on [tiles].
 * - Background persistence is debounced to 500 ms via [AppPreferencesStore].
 */
class DefaultQuickAccessRepository(
    private val store: AppPreferencesStore,
    private val scope: CoroutineScope,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : QuickAccessRepository {

    private val _tiles = MutableStateFlow<List<QuickAccessItem>>(emptyList())
    override val tiles: StateFlow<List<QuickAccessItem>> = _tiles.asStateFlow()

    init {
        val cached = store.getString(AppPreferencesStore.KEY_TILES)
        if (cached != null) {
            try {
                _tiles.value = json.decodeFromString(cached)
            } catch (_: Exception) {}
        } else {
            _tiles.value = TileRules.createSeedTiles(System.currentTimeMillis())
        }

        scope.launch {
            val diskJson = store.observeString(AppPreferencesStore.KEY_TILES).first()
            if (diskJson != null) {
                try {
                    val loaded = json.decodeFromString<List<QuickAccessItem>>(diskJson)
                    _tiles.value = loaded
                } catch (_: Exception) {}
            } else {
                persist()
            }
        }
    }

    override suspend fun addTile(title: String, url: String): TileRules.ValidationResult {
        val validation = TileRules.validate(title, url, _tiles.value)
        if (validation !is TileRules.ValidationResult.Valid) {
            return validation
        }

        val resolved = UrlResolver.resolve(url)
        val validUrl = (resolved as UrlResolution.Url).url
        val origin = SiteCompatibilityProfile.extractOrigin(validUrl) ?: validUrl

        val newItem = QuickAccessItem(
            id = UUID.randomUUID().toString(),
            title = title.trim(),
            url = validUrl,
            origin = origin,
            createdAt = System.currentTimeMillis()
        )

        _tiles.value = _tiles.value + newItem
        persist()
        return TileRules.ValidationResult.Valid
    }

    override suspend fun updateTile(
        id: String,
        title: String,
        url: String
    ): TileRules.ValidationResult {
        val validation = TileRules.validate(title, url, _tiles.value, editingTileId = id)
        if (validation !is TileRules.ValidationResult.Valid) {
            return validation
        }

        val resolved = UrlResolver.resolve(url)
        val validUrl = (resolved as UrlResolution.Url).url
        val origin = SiteCompatibilityProfile.extractOrigin(validUrl) ?: validUrl

        val index = _tiles.value.indexOfFirst { it.id == id }
        if (index == -1) {
            return TileRules.ValidationResult.InvalidTitle("Tile not found")
        }

        val current = _tiles.value[index]
        val updated = current.copy(
            title = title.trim(),
            url = validUrl,
            origin = origin
        )

        val updatedList = _tiles.value.toMutableList()
        updatedList[index] = updated
        _tiles.value = updatedList
        persist()
        return TileRules.ValidationResult.Valid
    }

    override suspend fun removeTile(id: String): Boolean {
        val originalSize = _tiles.value.size
        val filtered = _tiles.value.filterNot { it.id == id }
        if (filtered.size != originalSize) {
            _tiles.value = filtered
            persist()
            return true
        }
        return false
    }

    override suspend fun moveTile(fromIndex: Int, toIndex: Int): Boolean {
        val currentList = _tiles.value.toMutableList()
        if (fromIndex !in currentList.indices || toIndex !in currentList.indices) {
            return false
        }
        if (fromIndex == toIndex) return true

        val item = currentList.removeAt(fromIndex)
        currentList.add(toIndex, item)
        _tiles.value = currentList
        persist()
        return true
    }

    override fun findByOrigin(origin: String): QuickAccessItem? {
        val normalized = origin.trim().lowercase()
        return _tiles.value.firstOrNull {
            it.origin.trim().lowercase() == normalized
        }
    }

    override suspend fun flush() {
        store.flush()
    }

    private fun persist() {
        scope.launch {
            val serialized = json.encodeToString(_tiles.value)
            store.putString(AppPreferencesStore.KEY_TILES, serialized)
        }
    }
}
