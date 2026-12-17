package com.redmcid.musicplayer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FallbackArt(modifier: Modifier = Modifier) {
    val base = MaterialTheme.colorScheme.surface
    val soft = MaterialTheme.colorScheme.primaryContainer
    val mid = MaterialTheme.colorScheme.secondary
    val strong = MaterialTheme.colorScheme.primary
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(base)
        drawPath(
            Path().apply {
                moveTo(0f, 0f)
                lineTo(w * 0.22f, 0f)
                cubicTo(w * 0.26f, h * 0.25f, w * 0.18f, h * 0.45f, w * 0.30f, h * 0.62f)
                cubicTo(w * 0.14f, h * 0.75f, w * 0.10f, h * 0.88f, w * 0.20f, h)
                lineTo(0f, h)
                close()
            },
            color = soft
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.48f, 0f)
                lineTo(w, 0f)
                lineTo(w, h * 0.30f)
                cubicTo(w * 0.85f, h * 0.42f, w * 0.70f, h * 0.40f, w * 0.56f, h * 0.30f)
                cubicTo(w * 0.48f, h * 0.22f, w * 0.44f, h * 0.10f, w * 0.48f, 0f)
                close()
            },
            color = mid
        )
        drawPath(
            Path().apply {
                moveTo(w * 0.62f, h)
                cubicTo(w * 0.66f, h * 0.80f, w * 0.80f, h * 0.72f, w, h * 0.84f)
                lineTo(w, h)
                close()
            },
            color = strong
        )
        val badgeRadius = size.minDimension * 0.40f
        drawPath(scallopPath(w / 2f, h / 2f, badgeRadius), color = Color.White)
        drawDoubleNote(Offset(w / 2f, h / 2f), badgeRadius * 2f * 0.32f, strong)
    }
}

private fun DrawScope.drawDoubleNote(center: Offset, s: Float, color: Color) {
    val x0 = center.x - s / 2f
    val y0 = center.y - s / 2f
    fun p(nx: Float, ny: Float) = Offset(x0 + nx * s, y0 + ny * s)

    val beam = Path().apply {
        moveTo(p(0.20f, 0.08f).x, p(0.20f, 0.08f).y)
        lineTo(p(0.99f, 0.00f).x, p(0.99f, 0.00f).y)
        lineTo(p(0.99f, 0.22f).x, p(0.99f, 0.22f).y)
        lineTo(p(0.20f, 0.30f).x, p(0.20f, 0.30f).y)
        close()
    }
    drawPath(beam, color = color)
    drawRect(color, topLeft = p(0.20f, 0.08f), size = Size(0.12f * s, 0.77f * s))
    drawRect(color, topLeft = p(0.87f, 0.00f), size = Size(0.12f * s, 0.70f * s))
    drawCircle(color, radius = 0.16f * s, center = p(0.16f, 0.84f))
    drawCircle(color, radius = 0.16f * s, center = p(0.83f, 0.73f))
}

private fun scallopPath(cx: Float, cy: Float, radius: Float, lobes: Int = 12, depth: Float = 0.06f): Path {
    val path = Path()
    val steps = 360
    for (i in 0..steps) {
        val t = i * 2 * PI / steps
        val r = radius * (1f + depth * cos(lobes * t).toFloat())
        val x = cx + r * cos(t).toFloat()
        val y = cy + r * sin(t).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
