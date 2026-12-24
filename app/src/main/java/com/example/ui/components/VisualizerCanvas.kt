package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.VisualizerStyle

@Composable
fun VisualizerCanvas(
    levels: List<Float>,
    style: VisualizerStyle,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Canvas(modifier = modifier) {
        if (levels.isEmpty() || size.width <= 0f || size.height <= 0f) return@Canvas
        val w = size.width
        val h = size.height
        val brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor))

        when (style) {
            VisualizerStyle.BARS -> {
                val count = if (compact) levels.size.coerceAtMost(10) else levels.size
                val gap = if (compact) 3.dp.toPx() else 5.dp.toPx()
                val barW = ((w - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
                for (i in 0 until count) {
                    val lvl = levels[i].coerceIn(0.08f, 1f)
                    val barH = (h * lvl).coerceAtLeast(4.dp.toPx())
                    val x = i * (barW + gap)
                    val y = (h - barH) / 2f
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                        alpha = if (lvl > 0.14f) 0.95f else 0.35f
                    )
                }
            }

            VisualizerStyle.WAVE -> {
                val path = Path()
                val midY = h / 2f
                val stepX = w / (levels.size - 1).coerceAtLeast(1)
                levels.forEachIndexed { idx, lvl ->
                    val sign = if (idx % 2 == 0) -1f else 1f
                    val y = midY + sign * lvl * (h * 0.44f)
                    val x = idx * stepX
                    if (idx == 0) path.moveTo(x, y)
                    else {
                        val prevX = (idx - 1) * stepX
                        val midX = (prevX + x) / 2f
                        path.quadraticTo(midX, midY, x, y)
                    }
                }
                drawPath(
                    path = path,
                    brush = brush,
                    style = Stroke(width = if (compact) 2.5.dp.toPx() else 3.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            VisualizerStyle.ORBS -> {
                val count = if (compact) 8 else levels.size.coerceAtMost(12)
                val spacing = w / count
                val maxR = (minOf(spacing * 0.42f, h * 0.44f)).coerceAtLeast(3.dp.toPx())
                for (i in 0 until count) {
                    val lvl = levels[i].coerceIn(0.10f, 1f)
                    val cx = spacing * i + spacing / 2f
                    val cy = h / 2f
                    val r = maxR * (0.28f + 0.72f * lvl)
                    drawCircle(
                        color = if (i % 2 == 0) primaryColor else secondaryColor,
                        radius = r,
                        center = Offset(cx, cy),
                        alpha = (0.30f + 0.65f * lvl).coerceIn(0.2f, 0.95f)
                    )
                }
            }
        }
    }
}
