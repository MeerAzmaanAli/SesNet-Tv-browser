package com.sesbyte.sesnet.input

/**
 * Operating input mode for browser navigation (FR-11, D-014).
 *
 * - POINTER: Virtual mouse cursor driven with acceleration on Choreographer (default).
 * - FOCUS: Directional spatial navigation stepping directly between web focusable elements.
 */
enum class InputMode {
    POINTER,
    FOCUS;

    /**
     * Toggles between pointer cursor and focus navigation modes.
     */
    fun toggle(): InputMode = if (this == POINTER) FOCUS else POINTER
}
