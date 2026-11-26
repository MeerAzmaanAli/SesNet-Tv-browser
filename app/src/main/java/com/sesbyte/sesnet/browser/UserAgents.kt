package com.sesbyte.sesnet.browser

import com.sesbyte.sesnet.domain.UserAgentMode

/**
 * User agent string manipulation and profile customization (HFR-27).
 *
 * Strips the WebView `wv` token so websites do not restrict features or treat
 * TVBrowse as an embedded mobile webview, and produces tailored TV/Desktop/Mobile strings.
 */
object UserAgents {

    private const val DESKTOP_UA =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

    private const val TV_LEANBACK_UA =
        "Mozilla/5.0 (Linux; Android 10; BRAVIA 4K 2020 Build/PKG6.4960.0628EUA) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36 CrKey/1.54.248666 Large/TV Leanback"

    /**
     * Cleans [rawUserAgent] by removing the `wv` token and mobile version indicators (HFR-27).
     */
    fun cleanChromeUserAgent(rawUserAgent: String): String {
        return rawUserAgent
            .replace("; wv", "")
            .replace("wv;", "")
            .replace("Version/4.0 ", "")
            .trim()
    }

    /**
     * Resolves the appropriate User-Agent string for the given [mode] based on [baseUserAgent].
     */
    fun resolveUserAgent(baseUserAgent: String, mode: UserAgentMode): String {
        val cleanedBase = cleanChromeUserAgent(baseUserAgent)
        return when (mode) {
            UserAgentMode.AUTO -> cleanedBase
            UserAgentMode.TV -> TV_LEANBACK_UA
            UserAgentMode.DESKTOP -> DESKTOP_UA
            UserAgentMode.MOBILE -> {
                // If base has desktop signatures, ensure Mobile token is present
                if (!cleanedBase.contains("Mobile")) {
                    cleanedBase.replace("Safari/537.36", "Mobile Safari/537.36")
                } else {
                    cleanedBase
                }
            }
        }
    }
}
