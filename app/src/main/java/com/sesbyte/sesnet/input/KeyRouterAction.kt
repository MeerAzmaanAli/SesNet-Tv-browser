package com.sesbyte.sesnet.input

/**
 * Action determined by [KeyRouter] for a given remote key event (Section 4.5, Section 4.10).
 */
sealed interface KeyRouterAction {
    /**
     * Pass through to underlying Android system/IME.
     */
    data object PassThrough : KeyRouterAction

    /**
     * Handled by Compose focus tree (Home, Settings, Dialogs, Overlay).
     */
    data object FocusCompose : KeyRouterAction

    /**
     * Dispatches directional movement vector to CursorEngine.
     */
    data class MoveCursor(val directionMask: Int, val isDown: Boolean) : KeyRouterAction

    /**
     * Injects synthetic touch tap / long press at cursor position.
     */
    data class CursorClick(val isDown: Boolean) : KeyRouterAction

    /**
     * Forwards directional/confirm event to WebView (Focus mode).
     */
    data object ForwardToWebView : KeyRouterAction

    /**
     * Forwards media key event to page media element (FR-14, HFR-17).
     */
    data object ForwardToMedia : KeyRouterAction

    /**
     * Toggles visibility of the top Overlay toolbar (D-012).
     */
    data object ToggleOverlay : KeyRouterAction

    /**
     * Executes back navigation according to the [BackTarget] priority chain (HFR-11).
     */
    data class HandleBack(val target: BackTarget) : KeyRouterAction

    /**
     * Scrolls page up or down (Channel Up/Down, Page Up/Down).
     */
    data class PageScroll(val isUp: Boolean) : KeyRouterAction

    /**
     * Scrolls page or hovered container directly while cursor is anchored in Scroll Lock mode.
     */
    data class ScrollAtCursor(val directionMask: Int, val isDown: Boolean) : KeyRouterAction

    /**
     * Toggles Anchored 4-Way Scroll Lock mode while in Pointer mode.
     */
    data object ToggleScrollLock : KeyRouterAction

    /**
     * Exits Anchored 4-Way Scroll Lock mode back to normal Pointer mode.
     */
    data object ExitScrollLock : KeyRouterAction

    /**
     * Consumes key without taking action.
     */
    data object Consume : KeyRouterAction
}
