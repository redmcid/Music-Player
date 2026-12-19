package com.redmcid.musicplayer.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import com.redmcid.musicplayer.service.AudioEnergy
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

@Composable
fun RosetteVinyl(
    playing: Boolean,
    spinEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val background = MaterialTheme.colorScheme.primaryContainer
    val accent = MaterialTheme.colorScheme.primary

    // Faktor 0..1 untuk play dan pause yang bertahap (tidak diubah dari sebelumnya)
    val playFactor by animateFloatAsState(
        targetValue = if (playing && spinEnabled) 1f else 0f,
        animationSpec = tween(durationMillis = if (playing) 600 else 1200, easing = LinearEasing),
        label = "rosette play factor"
    )
    val currentPlayFactor by rememberUpdatedState(playFactor)

    var angle by remember { mutableFloatStateOf(0f) }
    var energy by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(spinEnabled) {
        if (!spinEnabled) return@LaunchedEffect
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now

                // Energi dibaca tiap frame, lalu dihaluskan agar putaran tidak kasar
                energy += (AudioEnergy.level - energy) * (1f - exp(-dt * 6f))

                // 15 derajat/detik saat tenang, sampai 360 derajat/detik saat keras
                val speed = (15f + (360f - 15f) * energy) * currentPlayFactor
                angle = (angle + speed * dt) % 360f
            }
        }
    }

    Canvas(modifier.fillMaxSize()) {
        // Latar tetap diam
        drawRect(background)

        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = min(size.width, size.height) * 0.36f

        // Hanya kelopak yang berputar
        rotate(degrees = if (spinEnabled) angle else 0f, pivot = center) {
            drawPath(scallopPath(center.x, center.y, radius), color = Color.White)
        }

        // Not tetap diam
        drawDoubleNote(center, radius * 2f * 0.32f, accent)
    }
}

private fun DrawScope.drawDoubleNote(center: Offset, s: Float, color: Color) {
    val x0 = center.x - s / 2f
    val y0 = center.y - s / 2f
    fun p(nx: Float, ny: Float) = Offset(x0 + nx * s, y0 + ny * s)

    val beam = Path().apply {
        val a = p(0.20f, 0.08f)
        val b = p(0.99f, 0.00f)
        val c = p(0.99f, 0.22f)
        val d = p(0.20f, 0.30f)
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(c.x, c.y)
        lineTo(d.x, d.y)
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
