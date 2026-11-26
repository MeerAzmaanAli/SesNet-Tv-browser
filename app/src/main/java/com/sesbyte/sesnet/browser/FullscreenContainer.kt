package com.sesbyte.sesnet.browser

import android.content.Context
import android.util.AttributeSet
import android.widget.FrameLayout

/**
 * Dedicated hardware-accelerated container for hosting fullscreen HTML5 video views (FR-14, Section 4.5).
 * Placed in the view hierarchy above the standard WebView and managed by [FullscreenVideoHolder].
 */
class FullscreenContainer @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr)
