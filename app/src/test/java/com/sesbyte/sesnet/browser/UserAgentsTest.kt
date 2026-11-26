package com.sesbyte.sesnet.browser

import com.sesbyte.sesnet.domain.UserAgentMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for UserAgents string generation and token stripping (HFR-27).
 */
class UserAgentsTest {

    @Test
    fun cleanChromeUserAgent_stripsWvToken() {
        val rawWebViewUa =
            "Mozilla/5.0 (Linux; U; Android 10; en-us; Pixel 4 Build/QD1A.190821.011.C4; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/78.0.3904.108 Mobile Safari/537.36"

        val cleaned = UserAgents.cleanChromeUserAgent(rawWebViewUa)
        assertFalse("Cleaned UA must not contain '; wv'", cleaned.contains("; wv"))
        assertFalse("Cleaned UA must not contain 'Version/4.0'", cleaned.contains("Version/4.0"))
        assertTrue("Cleaned UA must retain Chrome version", cleaned.contains("Chrome/78.0.3904.108"))
    }

    @Test
    fun resolveUserAgent_auto_usesCleanedBase() {
        val base = "Mozilla/5.0 (Linux; Android 11; wv) Chrome/90.0 Safari/537.36"
        val resolved = UserAgents.resolveUserAgent(base, UserAgentMode.AUTO)
        assertFalse(resolved.contains("wv"))
        assertTrue(resolved.contains("Chrome/90.0"))
    }

    @Test
    fun resolveUserAgent_tv_containsLeanbackSignature() {
        val resolved = UserAgents.resolveUserAgent("any", UserAgentMode.TV)
        assertTrue("TV UA must contain 'Leanback'", resolved.contains("Leanback"))
        assertTrue("TV UA must contain 'Large/TV'", resolved.contains("Large/TV"))
    }

    @Test
    fun resolveUserAgent_desktop_containsX11Linux() {
        val resolved = UserAgents.resolveUserAgent("any", UserAgentMode.DESKTOP)
        assertTrue("Desktop UA must contain 'X11; Linux x86_64'", resolved.contains("X11; Linux x86_64"))
        assertFalse("Desktop UA must not contain Mobile", resolved.contains("Mobile"))
    }

    @Test
    fun resolveUserAgent_mobile_ensuresMobileToken() {
        val baseDesktop = "Mozilla/5.0 (Linux; Android 10) Chrome/90.0 Safari/537.36"
        val resolved = UserAgents.resolveUserAgent(baseDesktop, UserAgentMode.MOBILE)
        assertTrue("Mobile UA must contain Mobile token", resolved.contains("Mobile"))
    }
}
