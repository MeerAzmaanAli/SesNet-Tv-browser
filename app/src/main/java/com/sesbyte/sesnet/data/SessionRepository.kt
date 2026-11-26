package com.sesbyte.sesnet.data

import com.sesbyte.sesnet.domain.SessionState
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository interface for managing browser session persistence across process death (HFR-02).
 */
interface SessionRepository {

    /**
     * Observable stream of the last active browser session state.
     */
    val session: StateFlow<SessionState>

    /**
     * Updates active browser session parameters.
     *
     * @param lastUrl URL currently loaded in browser, or null if on Home.
     * @param mode Active navigation mode ("POINTER" or "FOCUS").
     * @param zoom Active viewport zoom percentage.
     */
    suspend fun updateSession(lastUrl: String?, mode: String, zoom: Int)

    /**
     * Clears persisted session state (resets to defaults).
     */
    suspend fun clearSession()

    /**
     * Immediately flushes debounced session writes to disk (HFR-08).
     */
    suspend fun flush()
}
