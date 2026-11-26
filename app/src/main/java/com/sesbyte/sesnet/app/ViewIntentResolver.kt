package com.sesbyte.sesnet.app

import android.content.Intent
import com.sesbyte.sesnet.domain.SearchEngine
import com.sesbyte.sesnet.domain.UrlResolution
import com.sesbyte.sesnet.domain.UrlResolver

/**
 * Resolves incoming Android VIEW intents into valid browseable URLs (FR-22, Section 4.8).
 */
object ViewIntentResolver {

    /**
     * Extracts and validates the target URL from an incoming ACTION_VIEW intent.
     *
     * @param intent The incoming intent.
     * @return Valid resolved web URL, or null if invalid, blocked, or missing.
     */
    fun extractUrl(intent: Intent?): String? = extractUrl(intent?.action, intent?.dataString)

    /**
     * Extracts and validates the target URL from an action and data string.
     *
     * @param action Intent action.
     * @param dataString Raw data URL string.
     * @return Valid resolved web URL, or null if invalid, blocked, or missing.
     */
    fun extractUrl(action: String?, dataString: String?): String? {
        if (action != Intent.ACTION_VIEW) return null
        val raw = dataString ?: return null
        return when (val res = UrlResolver.resolve(raw, SearchEngine.GOOGLE)) {
            is UrlResolution.Url -> res.url
            is UrlResolution.Search -> res.queryUrl
            is UrlResolution.Blocked -> null
        }
    }
}
