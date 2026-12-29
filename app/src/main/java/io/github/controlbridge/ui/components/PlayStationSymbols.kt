package io.github.controlbridge.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class PsFaceSymbol {
    CROSS,
    CIRCLE,
    SQUARE,
    TRIANGLE,
}

/**
 * Crisp geometric PlayStation face button glyph drawn with Compose Canvas
 * so strokes stay identical and razor-sharp across all Android fonts.
 */
@Composable
fun PlayStationSymbol(
    symbol: PsFaceSymbol,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
    strokeWidth: Dp = 1.8.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        val sw = strokeWidth.toPx()
        val pad = sw / 2f + this.size.minDimension * 0.08f
        val left = pad
        val top = pad
        val right = this.size.width - pad
        val bottom = this.size.height - pad
        val w = right - left
        val h = bottom - top

        when (symbol) {
            PsFaceSymbol.CROSS -> {
                drawLine(tint, Offset(left, top), Offset(right, bottom), sw, StrokeCap.Square)
                drawLine(tint, Offset(right, top), Offset(left, bottom), sw, StrokeCap.Square)
            }

            PsFaceSymbol.CIRCLE -> {
                drawCircle(
                    color = tint,
                    radius = minOf(w, h) / 2f,
                    center = Offset(this.size.width / 2f, this.size.height / 2f),
                    style = Stroke(width = sw),
                )
            }

            PsFaceSymbol.SQUARE -> {
                drawRect(
                    color = tint,
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    style = Stroke(width = sw, join = StrokeJoin.Miter),
                )
            }

            PsFaceSymbol.TRIANGLE -> {
                val path = Path().apply {
                    moveTo(this@Canvas.size.width / 2f, top)
                    lineTo(right, bottom)
                    lineTo(left, bottom)
                    close()
                }
                drawPath(
                    path = path,
                    color = tint,
                    style = Stroke(width = sw, join = StrokeJoin.Miter),
                )
            }
        }
    }
}
