package com.sesbyte.sesnet.data

import com.sesbyte.sesnet.domain.SessionState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Default implementation of [SessionRepository] (HFR-02).
 *
 * Persists session state to [AppPreferencesStore.KEY_SESSION] with in-memory caching.
 */
class DefaultSessionRepository(
    private val store: AppPreferencesStore,
    private val scope: CoroutineScope,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : SessionRepository {

    private val _session = MutableStateFlow(SessionState())
    override val session: StateFlow<SessionState> = _session.asStateFlow()

    init {
        loadSession()
    }

    private fun loadSession() {
        val raw = store.getString(AppPreferencesStore.KEY_SESSION)
        if (!raw.isNullOrBlank()) {
            try {
                _session.value = json.decodeFromString<SessionState>(raw)
            } catch (_: Exception) {
                _session.value = SessionState()
            }
        }
    }

    override suspend fun updateSession(lastUrl: String?, mode: String, zoom: Int) {
        val updated = SessionState(
            lastUrl = lastUrl,
            mode = mode,
            zoom = zoom,
            savedAt = System.currentTimeMillis()
        )
        _session.value = updated
        scope.launch {
            val serialized = json.encodeToString(updated)
            store.putString(AppPreferencesStore.KEY_SESSION, serialized)
        }
    }

    override suspend fun clearSession() {
        val reset = SessionState()
        _session.value = reset
        scope.launch {
            val serialized = json.encodeToString(reset)
            store.putString(AppPreferencesStore.KEY_SESSION, serialized)
        }
    }

    override suspend fun flush() {
        store.flush()
    }
}
