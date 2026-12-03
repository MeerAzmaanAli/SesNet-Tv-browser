package com.sesbyte.sesnet.input

import android.view.KeyEvent

/**
 * Android remote key classification and action mapping (Section 4.10, D-012).
 *
 * Classifies remote key codes for directional navigation, OK/click, Back, Menu,
 * channel/page scroll, and media controls.
 */
object KeyMap {

    /**
     * Checks if key code corresponds to D-pad directional arrows.
     */
    fun isDirectional(keyCode: Int): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP,
            KeyEvent.KEYCODE_DPAD_DOWN,
            KeyEvent.KEYCODE_DPAD_LEFT,
            KeyEvent.KEYCODE_DPAD_RIGHT -> true
            else -> false
        }
    }

    /**
     * Checks if key code corresponds to OK, Center, or Enter actions.
     */
    fun isConfirm(keyCode: Int): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_ENTER,
            KeyEvent.KEYCODE_NUMPAD_ENTER -> true
            else -> false
        }
    }

    /**
     * Checks if key code corresponds to the Back button.
     */
    fun isBack(keyCode: Int): Boolean {
        return keyCode == KeyEvent.KEYCODE_BACK
    }

    /**
     * Checks if key code corresponds to the Menu button.
     */
    fun isMenu(keyCode: Int): Boolean {
        return keyCode == KeyEvent.KEYCODE_MENU
    }

    /**
     * Checks if key code corresponds to Assistant, Voice Assist, or Search keys used to toggle Scroll Lock.
     */
    fun isScrollToggle(keyCode: Int): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_ASSIST,
            KeyEvent.KEYCODE_VOICE_ASSIST,
            KeyEvent.KEYCODE_SEARCH -> true
            else -> false
        }
    }

    /**
     * Checks if key code corresponds to Channel Up/Down or Page Up/Down keys.
     */
    fun isPageScroll(keyCode: Int): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_CHANNEL_UP,
            KeyEvent.KEYCODE_CHANNEL_DOWN,
            KeyEvent.KEYCODE_PAGE_UP,
            KeyEvent.KEYCODE_PAGE_DOWN -> true
            else -> false
        }
    }

    /**
     * Checks if key code corresponds to playback media controls.
     */
    fun isMedia(keyCode: Int): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_MEDIA_STOP,
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
            KeyEvent.KEYCODE_MEDIA_REWIND,
            KeyEvent.KEYCODE_MEDIA_NEXT,
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> true
            else -> false
        }
    }

    /**
     * Converts a directional key code into its corresponding [CursorMath] bitmask.
     */
    fun toDirectionMask(keyCode: Int): Int {
        return when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> CursorMath.DIR_UP
            KeyEvent.KEYCODE_DPAD_DOWN -> CursorMath.DIR_DOWN
            KeyEvent.KEYCODE_DPAD_LEFT -> CursorMath.DIR_LEFT
            KeyEvent.KEYCODE_DPAD_RIGHT -> CursorMath.DIR_RIGHT
            else -> CursorMath.DIR_NONE
        }
    }
}
