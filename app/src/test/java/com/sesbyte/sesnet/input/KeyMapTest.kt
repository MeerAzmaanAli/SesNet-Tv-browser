package com.sesbyte.sesnet.input

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [KeyMap] classifications and action resolution (Section 4.10, D-012).
 */
class KeyMapTest {

    @Test
    fun isDirectional_identifiesAllDpadDirections() {
        assertTrue(KeyMap.isDirectional(KeyEvent.KEYCODE_DPAD_UP))
        assertTrue(KeyMap.isDirectional(KeyEvent.KEYCODE_DPAD_DOWN))
        assertTrue(KeyMap.isDirectional(KeyEvent.KEYCODE_DPAD_LEFT))
        assertTrue(KeyMap.isDirectional(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertFalse(KeyMap.isDirectional(KeyEvent.KEYCODE_DPAD_CENTER))
        assertFalse(KeyMap.isDirectional(KeyEvent.KEYCODE_BACK))
    }

    @Test
    fun isConfirm_identifiesCenterAndEnterKeys() {
        assertTrue(KeyMap.isConfirm(KeyEvent.KEYCODE_DPAD_CENTER))
        assertTrue(KeyMap.isConfirm(KeyEvent.KEYCODE_ENTER))
        assertTrue(KeyMap.isConfirm(KeyEvent.KEYCODE_NUMPAD_ENTER))
        assertFalse(KeyMap.isConfirm(KeyEvent.KEYCODE_SPACE))
    }

    @Test
    fun isMenu_identifiesMenuKey() {
        assertTrue(KeyMap.isMenu(KeyEvent.KEYCODE_MENU))
        assertFalse(KeyMap.isMenu(KeyEvent.KEYCODE_BACK))
    }

    @Test
    fun isPageScroll_identifiesChannelAndPageKeys() {
        assertTrue(KeyMap.isPageScroll(KeyEvent.KEYCODE_CHANNEL_UP))
        assertTrue(KeyMap.isPageScroll(KeyEvent.KEYCODE_CHANNEL_DOWN))
        assertTrue(KeyMap.isPageScroll(KeyEvent.KEYCODE_PAGE_UP))
        assertTrue(KeyMap.isPageScroll(KeyEvent.KEYCODE_PAGE_DOWN))
        assertFalse(KeyMap.isPageScroll(KeyEvent.KEYCODE_VOLUME_UP))
    }

    @Test
    fun isMedia_identifiesAllStandardMediaKeys() {
        assertTrue(KeyMap.isMedia(KeyEvent.KEYCODE_MEDIA_PLAY))
        assertTrue(KeyMap.isMedia(KeyEvent.KEYCODE_MEDIA_PAUSE))
        assertTrue(KeyMap.isMedia(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        assertTrue(KeyMap.isMedia(KeyEvent.KEYCODE_MEDIA_STOP))
        assertTrue(KeyMap.isMedia(KeyEvent.KEYCODE_MEDIA_FAST_FORWARD))
        assertTrue(KeyMap.isMedia(KeyEvent.KEYCODE_MEDIA_REWIND))
        assertTrue(KeyMap.isMedia(KeyEvent.KEYCODE_MEDIA_NEXT))
        assertTrue(KeyMap.isMedia(KeyEvent.KEYCODE_MEDIA_PREVIOUS))
        assertFalse(KeyMap.isMedia(KeyEvent.KEYCODE_M))
    }

    @Test
    fun mapKeyCodeToDirectionMask_returnsExactBitmask() {
        assertEquals(CursorMath.DIR_UP, KeyMap.toDirectionMask(KeyEvent.KEYCODE_DPAD_UP))
        assertEquals(CursorMath.DIR_DOWN, KeyMap.toDirectionMask(KeyEvent.KEYCODE_DPAD_DOWN))
        assertEquals(CursorMath.DIR_LEFT, KeyMap.toDirectionMask(KeyEvent.KEYCODE_DPAD_LEFT))
        assertEquals(CursorMath.DIR_RIGHT, KeyMap.toDirectionMask(KeyEvent.KEYCODE_DPAD_RIGHT))
        assertEquals(CursorMath.DIR_NONE, KeyMap.toDirectionMask(KeyEvent.KEYCODE_DPAD_CENTER))
    }

    @Test
    fun isScrollToggle_matchesAssistantAndSearchKeys() {
        assertTrue(KeyMap.isScrollToggle(KeyEvent.KEYCODE_ASSIST))
        assertTrue(KeyMap.isScrollToggle(KeyEvent.KEYCODE_VOICE_ASSIST))
        assertTrue(KeyMap.isScrollToggle(KeyEvent.KEYCODE_SEARCH))
        assertFalse(KeyMap.isScrollToggle(KeyEvent.KEYCODE_DPAD_UP))
        assertFalse(KeyMap.isScrollToggle(KeyEvent.KEYCODE_DPAD_CENTER))
    }
}
