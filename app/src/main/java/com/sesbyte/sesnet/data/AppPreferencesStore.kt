package com.sesbyte.sesnet.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/**
 * High-performance, memory-first DataStore wrapper (D-005, NFR-R2, HFR-45).
 *
 * Implements:
 * - Immediate in-memory reads/writes so the UI never blocks.
 * - Debounced background persistence (default 500 ms) preventing excessive disk writes.
 * - [flush] mechanism guaranteeing atomic disk persistence on lifecycle pause/stop.
 * - HFR-45 resilience: disk write failures retain state in memory, flag error, and never crash.
 */
class AppPreferencesStore(
    private val dataStore: DataStore<Preferences>,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val debounceMs: Long = 500L
) {

    companion object {
        val KEY_SETTINGS = stringPreferencesKey("settings_json")
        val KEY_TILES = stringPreferencesKey("tiles_json")
        val KEY_SITE_SETTINGS = stringPreferencesKey("site_settings_json")
        val KEY_SESSION = stringPreferencesKey("session_json")
    }

    private val cache = ConcurrentHashMap<Preferences.Key<String>, String>()
    private val dirtyKeys = ConcurrentHashMap.newKeySet<Preferences.Key<String>>()
    private val debounceJobs = ConcurrentHashMap<Preferences.Key<String>, Job>()
    private val writeMutex = Mutex()

    private val _hasWriteFailure = MutableStateFlow(false)
    val hasWriteFailure: StateFlow<Boolean> = _hasWriteFailure.asStateFlow()

    init {
        // Eagerly populate in-memory cache on background thread
        scope.launch(ioDispatcher) {
            try {
                val initialPrefs = dataStore.data.first()
                initialPrefs.asMap().forEach { (key, value) ->
                    @Suppress("UNCHECKED_CAST")
                    if (value is String) {
                        val stringKey = key as Preferences.Key<String>
                        cache.putIfAbsent(stringKey, value)
                    }
                }
            } catch (e: IOException) {
                _hasWriteFailure.value = true
            }
        }
    }

    /**
     * Synchronously returns the current in-memory cached value.
     */
    fun getString(key: Preferences.Key<String>): String? {
        return cache[key]
    }

    /**
     * Observes updates to the specified preference key.
     */
    fun observeString(key: Preferences.Key<String>): Flow<String?> {
        return dataStore.data
            .map { preferences -> preferences[key] ?: cache[key] }
            .flowOn(ioDispatcher)
    }

    /**
     * Immediately updates in-memory cache and schedules a debounced write to disk.
     */
    fun putString(key: Preferences.Key<String>, value: String) {
        cache[key] = value
        dirtyKeys.add(key)

        debounceJobs[key]?.cancel()
        debounceJobs[key] = scope.launch(ioDispatcher) {
            delay(debounceMs)
            persistSingleKey(key)
        }
    }

    /**
     * Flushes all pending in-memory dirty writes to DataStore disk atomically.
     * Guaranteed to persist on app background or stop.
     */
    suspend fun flush() {
        writeMutex.withLock {
            // Cancel all pending debounce timers
            debounceJobs.values.forEach { it.cancel() }
            debounceJobs.clear()

            if (dirtyKeys.isEmpty()) return

            val keysToPersist = dirtyKeys.toList()
            try {
                dataStore.edit { preferences ->
                    for (key in keysToPersist) {
                        val cachedValue = cache[key]
                        if (cachedValue != null) {
                            preferences[key] = cachedValue
                        } else {
                            preferences.remove(key)
                        }
                    }
                }
                dirtyKeys.removeAll(keysToPersist.toSet())
                _hasWriteFailure.value = false
            } catch (e: IOException) {
                // HFR-45: Keep state in memory, flag failure, retry on next flush
                _hasWriteFailure.value = true
            }
        }
    }

    /**
     * Persists a single key to DataStore under the write lock.
     */
    private suspend fun persistSingleKey(key: Preferences.Key<String>) {
        writeMutex.withLock {
            if (!dirtyKeys.contains(key)) return

            val value = cache[key]
            try {
                dataStore.edit { preferences ->
                    if (value != null) {
                        preferences[key] = value
                    } else {
                        preferences.remove(key)
                    }
                }
                dirtyKeys.remove(key)
                _hasWriteFailure.value = false
            } catch (e: IOException) {
                _hasWriteFailure.value = true
            }
        }
    }
}
