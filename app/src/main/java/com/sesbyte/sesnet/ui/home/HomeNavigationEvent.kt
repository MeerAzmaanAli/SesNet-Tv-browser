package com.sesbyte.sesnet.ui.home

/**
 * Navigation events dispatched by the Home screen (FR-02, FR-03).
 */
sealed interface HomeNavigationEvent {

    /**
     * Request to open [url] in the browser view.
     */
    data class OpenBrowser(val url: String) : HomeNavigationEvent
}
