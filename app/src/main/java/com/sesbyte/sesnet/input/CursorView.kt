package com.sesbyte.sesnet.input

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View

/**
 * Dedicated hardware-accelerated pointer cursor View for Android TV (D-008, NFR-A3, NFR-A5).
 *
 * Designed with:
 * - High-contrast outline ensuring >= 3:1 non-text contrast against any web background
 * - Pre-allocated Path and Paint objects ensuring zero allocation onDraw
 * - GPU-level scale transforms for click feedback
 */
class CursorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    companion object {
        const val DEFAULT_OUTLINE_COLOR: Int = 0xFF000000.toInt()
        const val PRESSED_SCALE: Float = 0.90f
        const val DEFAULT_SCALE: Float = 1.0f

        fun resolveSizeDp(sizeName: String?): Float {
            return when (sizeName?.uppercase()) {
                "SMALL" -> 24f
                "LARGE" -> 48f
                else -> 32f // Default MEDIUM
            }
        }

        fun resolveColor(colorName: String?): Int {
            return when (colorName?.uppercase()) {
                "YELLOW" -> 0xFFFFEB3B.toInt()
                "CYAN" -> 0xFF00E5FF.toInt()
                else -> 0xFFFFFFFF.toInt() // Default WHITE
            }
        }
    }

    private var cursorSizeDp: Float = 32f
    private var foregroundColor: Int = 0xFFFFFFFF.toInt()
    private var outlineColor: Int = DEFAULT_OUTLINE_COLOR
    private var isScrollMode: Boolean = false

    private val density: Float = resources.displayMetrics.density

    // Pre-allocated drawing objects (Rule 5: zero per-frame allocations)
    private val arrowPath = Path()
    private val outlinePath = Path()
    private val scrollCrossPath = Path()

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = foregroundColor
    }

    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
        color = outlineColor
    }

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        rebuildPaths()
    }

    /**
     * Updates visual style and dimensions based on accessibility settings (NFR-A5).
     */
    fun setCursorStyle(sizeDp: Float, colorInt: Int, outlineColorInt: Int = DEFAULT_OUTLINE_COLOR) {
        cursorSizeDp = sizeDp
        foregroundColor = colorInt
        outlineColor = outlineColorInt
        fillPaint.color = colorInt
        outlinePaint.color = outlineColorInt
        rebuildPaths()
        requestLayout()
        invalidate()
    }

    /**
     * Applies subtle scale feedback on click down/up without allocating memory.
     */
    fun setPressedState(isPressed: Boolean) {
        val targetScale = if (isPressed) PRESSED_SCALE else DEFAULT_SCALE
        scaleX = targetScale
        scaleY = targetScale
    }

    /**
     * Switches cursor visual between standard pointer arrow and 4-way scroll anchor reticle.
     */
    fun setScrollMode(enabled: Boolean) {
        if (isScrollMode != enabled) {
            isScrollMode = enabled
            invalidate()
        }
    }

    private fun rebuildPaths() {
        val sizePx = cursorSizeDp * density
        outlinePaint.strokeWidth = 2.5f * density

        arrowPath.reset()
        // Standard high-visibility pointer arrow path normalized to sizePx
        arrowPath.moveTo(0f, 0f)
        arrowPath.lineTo(sizePx * 0.70f, sizePx * 0.70f)
        arrowPath.lineTo(sizePx * 0.40f, sizePx * 0.70f)
        arrowPath.lineTo(sizePx * 0.55f, sizePx)
        arrowPath.lineTo(sizePx * 0.40f, sizePx * 1.05f)
        arrowPath.lineTo(sizePx * 0.25f, sizePx * 0.75f)
        arrowPath.lineTo(0f, sizePx * 0.95f)
        arrowPath.close()

        outlinePath.set(arrowPath)

        // 4-way scroll anchor cross centered within [0, sizePx]
        val c = sizePx * 0.50f
        val arm = sizePx * 0.42f
        val tip = sizePx * 0.16f
        val stem = sizePx * 0.08f
        scrollCrossPath.reset()
        // Up arrow
        scrollCrossPath.moveTo(c, c - arm)
        scrollCrossPath.lineTo(c + tip, c - arm + tip)
        scrollCrossPath.lineTo(c + stem, c - arm + tip)
        scrollCrossPath.lineTo(c + stem, c - stem)
        // Right arrow
        scrollCrossPath.lineTo(c + arm - tip, c - stem)
        scrollCrossPath.lineTo(c + arm - tip, c - tip)
        scrollCrossPath.lineTo(c + arm, c)
        scrollCrossPath.lineTo(c + arm - tip, c + tip)
        scrollCrossPath.lineTo(c + arm - tip, c + stem)
        // Down arrow
        scrollCrossPath.lineTo(c + stem, c + stem)
        scrollCrossPath.lineTo(c + stem, c + arm - tip)
        scrollCrossPath.lineTo(c + tip, c + arm - tip)
        scrollCrossPath.lineTo(c, c + arm)
        scrollCrossPath.lineTo(c - tip, c + arm - tip)
        scrollCrossPath.lineTo(c - stem, c + arm - tip)
        // Left arrow
        scrollCrossPath.lineTo(c - stem, c + stem)
        scrollCrossPath.lineTo(c - arm + tip, c + stem)
        scrollCrossPath.lineTo(c - arm + tip, c + tip)
        scrollCrossPath.lineTo(c - arm, c)
        scrollCrossPath.lineTo(c - arm + tip, c - tip)
        scrollCrossPath.lineTo(c - arm + tip, c - stem)
        scrollCrossPath.lineTo(c - stem, c - stem)
        scrollCrossPath.lineTo(c - stem, c - arm + tip)
        scrollCrossPath.lineTo(c - tip, c - arm + tip)
        scrollCrossPath.close()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val sizePx = (cursorSizeDp * density * 1.15f).toInt()
        setMeasuredDimension(sizePx, sizePx)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val activePath = if (isScrollMode) scrollCrossPath else arrowPath
        canvas.drawPath(activePath, outlinePaint)
        canvas.drawPath(activePath, fillPaint)
    }
}
