package com.sesbyte.sesnet.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.sesbyte.sesnet.domain.CursorColor
import com.sesbyte.sesnet.domain.CursorSize
import com.sesbyte.sesnet.ui.common.ThemeTokens

data class CursorColorsData(
    val fillColorInt: Int,
    val outlineColorInt: Int
)

object CursorLivePreviewHelper {
    fun resolveSizeDp(size: CursorSize): Float = when (size) {
        CursorSize.SMALL -> 24f
        CursorSize.MEDIUM -> 32f
        CursorSize.LARGE -> 48f
    }

    fun resolveColors(color: CursorColor): CursorColorsData = when (color) {
        CursorColor.DEFAULT -> CursorColorsData(0xFFFFFFFF.toInt(), 0xFF000000.toInt())
        CursorColor.HIGH_CONTRAST -> CursorColorsData(0xFFFFFF00.toInt(), 0xFF000000.toInt())
    }

    fun describeSpeed(speed: Int): String = when (speed) {
        1 -> "Slow (1/5)"
        2 -> "Moderate (2/5)"
        3 -> "Default (3/5)"
        4 -> "Fast (4/5)"
        else -> "Fastest (5/5)"
    }
}

/**
 * Live preview composable rendering the customized virtual cursor against dark and light swatches (NFR-A5).
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun CursorLivePreview(
    cursorSize: CursorSize,
    cursorColor: CursorColor,
    cursorSpeed: Int,
    accelerationOn: Boolean,
    modifier: Modifier = Modifier
) {
    val sizeDp = CursorLivePreviewHelper.resolveSizeDp(cursorSize)
    val colors = CursorLivePreviewHelper.resolveColors(cursorColor)
    val fillColor = Color(colors.fillColorInt)
    val outlineColor = Color(colors.outlineColorInt)
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ThemeTokens.Surface)
            .border(1.dp, ThemeTokens.SurfaceVariant, shape)
            .padding(20.dp)
            .semantics {
                this.contentDescription = "Cursor live preview: Size ${cursorSize.name}, Speed ${CursorLivePreviewHelper.describeSpeed(cursorSpeed)}"
            }
    ) {
        Column {
            Text(
                text = "Live Cursor Preview",
                fontSize = ThemeTokens.HeadlineSize,
                fontWeight = FontWeight.SemiBold,
                color = ThemeTokens.TextPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Dual-background preview swatch (dark and light side-by-side)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.dp, ThemeTokens.SurfaceVariant, RoundedCornerShape(8.dp))
                ) {
                    // Dark background swatch
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(100.dp)
                            .height(80.dp)
                            .background(Color(0xFF1E1E1E))
                    ) {
                        CursorArrowCanvas(sizeDp = sizeDp, fillColor = fillColor, outlineColor = outlineColor)
                    }

                    // Light background swatch
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(100.dp)
                            .height(80.dp)
                            .background(Color(0xFFF5F5F5))
                    ) {
                        CursorArrowCanvas(sizeDp = sizeDp, fillColor = fillColor, outlineColor = outlineColor)
                    }
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Speed: ${CursorLivePreviewHelper.describeSpeed(cursorSpeed)}",
                        fontSize = ThemeTokens.BodySize,
                        fontWeight = FontWeight.Medium,
                        color = ThemeTokens.FocusRing
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (accelerationOn) "Acceleration: Smooth" else "Acceleration: Linear",
                        fontSize = ThemeTokens.CaptionSize,
                        color = ThemeTokens.TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun CursorArrowCanvas(
    sizeDp: Float,
    fillColor: Color,
    outlineColor: Color
) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val w = size.width
        val h = size.height

        val path = Path().apply {
            moveTo(0f, 0f)
            lineTo(w * 0.9f, h * 0.65f)
            lineTo(w * 0.45f, h * 0.65f)
            lineTo(w * 0.70f, h)
            lineTo(w * 0.50f, h)
            lineTo(w * 0.28f, h * 0.65f)
            lineTo(0f, h * 0.9f)
            close()
        }

        drawPath(path = path, color = fillColor)
        drawPath(path = path, color = outlineColor, style = Stroke(width = 3.dp.toPx()))
    }
}
