package com.redmcid.simplemusicplayer.ui.components // sesuaikan dengan package proyekmu

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

// Nilai perkiraan dari screenshot, silakan sesuaikan
private val BarHeight = 32.dp
private val TrackStroke = 3.dp        // garis datar yang belum diputar
private val WaveStroke = 4.dp         // garis bergelombang yang sudah diputar
private val WaveAmplitude = 6.dp
private val WaveLength = 40.dp
private val EndDotRadius = 2.dp
private val StartDotRadius = 3.dp
private val ThumbRadius = 8.dp

@Composable
fun WavyProgressBar(
    progress: Float,
    onSeek: (Float) -> Unit,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val fraction = progress.coerceIn(0f, 1f)
    val activeColor = androidx.compose.material3.MaterialTheme.colorScheme.primary
    val trackColor = activeColor.copy(alpha = 0.25f)

    val transition = rememberInfiniteTransition(label = "wavy-transition")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavy-phase",
    )

    // Gelombang meredam jadi garis lurus saat pause
    val amplitudeFactor by animateFloatAsState(
        targetValue = if (isPlaying) 1f else 0f,
        label = "wavy-amplitude",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(BarHeight)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeek((offset.x / size.width).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    onSeek((change.position.x / size.width).coerceIn(0f, 1f))
                }
            },
    ) {
        val inset = ThumbRadius.toPx()
        val startX = inset
        val endX = size.width - inset
        val centerY = size.height / 2f
        val activeX = startX + (endX - startX) * fraction
        val ampPx = WaveAmplitude.toPx() * amplitudeFactor
        val waveLenPx = WaveLength.toPx()

        // Titik awal di kiri
        drawCircle(
            color = activeColor,
            radius = StartDotRadius.toPx(),
            center = Offset(startX, centerY),
        )

        // Garis datar yang belum diputar, dari thumb sampai ujung kanan
        drawLine(
            color = trackColor,
            start = Offset(activeX, centerY),
            end = Offset(endX, centerY),
            strokeWidth = TrackStroke.toPx(),
            cap = StrokeCap.Round,
        )

        // Titik akhir di kanan
        drawCircle(
            color = trackColor,
            radius = EndDotRadius.toPx(),
            center = Offset(endX, centerY),
        )

        // Garis bergelombang yang sudah diputar, dari titik awal sampai thumb
        if (activeX > startX) {
            fun yAt(x: Float): Float =
                centerY + ampPx * sin(2f * PI.toFloat() * (x - startX) / waveLenPx - phase)

            val path = Path().apply { moveTo(startX, yAt(startX)) }
            var x = startX
            val step = 2f
            while (x < activeX) {
                x = min(x + step, activeX)
                path.lineTo(x, yAt(x))
            }
            drawPath(
                path = path,
                color = activeColor,
                style = Stroke(width = WaveStroke.toPx(), cap = StrokeCap.Round),
            )
        }

        // Thumb berbentuk lingkaran, diam di garis tengah
        drawCircle(
            color = activeColor,
            radius = ThumbRadius.toPx(),
            center = Offset(activeX, centerY),
        )
    }
}
