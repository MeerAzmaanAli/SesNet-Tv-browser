package com.sesbyte.sesnet.browser

import android.view.KeyEvent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [MediaKeyRouter] (FR-14, HFR-17).
 */
class MediaKeyRouterTest {

    private lateinit var router: MediaKeyRouter

    @Before
    fun setUp() {
        router = MediaKeyRouter()
    }

    @Test
    fun isMediaKey_recognizesAllStandardRemoteMediaKeys() {
        val mediaKeys = listOf(
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_STOP,
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
            KeyEvent.KEYCODE_MEDIA_REWIND,
            KeyEvent.KEYCODE_MEDIA_NEXT,
            KeyEvent.KEYCODE_MEDIA_PREVIOUS
        )

        for (keyCode in mediaKeys) {
            assertTrue("Expected keyCode $keyCode to be recognized as a media key", router.isMediaKey(keyCode))
        }
    }

    @Test
    fun isMediaKey_rejectsNavigationAndStandardKeys() {
        val nonMediaKeys = listOf(
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT,
            KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_MENU,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_A,
            KeyEvent.KEYCODE_VOLUME_UP,
            KeyEvent.KEYCODE_VOLUME_DOWN
        )

        for (keyCode in nonMediaKeys) {
            assertFalse("Expected keyCode $keyCode NOT to be recognized as a media key", router.isMediaKey(keyCode))
        }
    }
}
