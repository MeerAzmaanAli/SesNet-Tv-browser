package com.sesbyte.sesnet.browser

/**
 * Actions invoked by internal browser schemes (tvbrowse-internal://...) (Section 4.7, NFR-S3).
 */
enum class InternalAction {
    RETRY,
    HOME,
    BACK,
    PROCEED,
    UNKNOWN
}
