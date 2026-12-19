package com.redmcid.musicplayer.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.redmcid.musicplayer.data.AppPreferences
import com.redmcid.musicplayer.data.PlayerSettings
import com.redmcid.musicplayer.service.AudioEnergy
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

private val TWO_PI = (2.0 * PI).toFloat()

@Composable
fun WavySeekBar(
    shownFraction: Float,
    isPlaying: Boolean,
    isScrubbing: Boolean,
    onScrubChange: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit
) {
    val context = LocalContext.current
    val preferences = remember(context) { AppPreferences(context) }
    val settings by preferences.settings.collectAsState(initial = PlayerSettings())
    val reactive = settings.enableReactiveWave

    val density = LocalDensity.current
    val baseAmp = with(density) { 4.dp.toPx() }
    val minAmp = with(density) { 2.dp.toPx() }
    val maxAmp = with(density) { 10.dp.toPx() }
    val inset = 9.dp
    val active = isPlaying && !isScrubbing

    val currentOnScrubChange by rememberUpdatedState(onScrubChange)
    val currentOnScrubEnd by rememberUpdatedState(onScrubEnd)

    // Posisi yang diminta (dari pemutar), dan posisi yang benar-benar ditampilkan.
    // Posisi yang ditampilkan bergerak halus menuju posisi yang diminta setiap frame.
    val target by rememberUpdatedState(shownFraction)
    val scrubbingNow by rememberUpdatedState(isScrubbing)
    var display by remember { mutableFloatStateOf(shownFraction) }

    var phase by remember { mutableFloatStateOf(0f) }
    var amp by remember { mutableFloatStateOf(0f) }
    var speed by remember { mutableFloatStateOf(0f) }
    var energy by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(active, reactive) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now

                // Posisi: saat digeser atau lompat jauh (ganti lagu), langsung ikut.
                // Selain itu, bergerak halus menuju posisi pemutar.
                val t = target
                display = when {
                    scrubbingNow -> t
                    abs(t - display) > 0.25f -> t
                    else -> display + (t - display) * (1f - exp(-dt * 12f))
                }

                // Energi audio: naik cepat saat boom, turun perlahan saat tenang
                val raw = if (reactive && active) AudioEnergy.level else 0f
                val k = if (raw > energy) 18f else 5f
                energy += (raw - energy) * (1f - exp(-dt * k))

                val targetAmp = when {
                    !active -> 0f
                    reactive -> minAmp + (maxAmp - minAmp) * energy
                    else -> baseAmp
                }
                val targetSpeed = when {
                    !active -> 0f
                    reactive -> 0.4f + 2.6f * energy
                    else -> 1f
                }
                amp += (targetAmp - amp) * (1f - exp(-dt * 8f))
                speed += (targetSpeed - speed) * (1f - exp(-dt * 4f))

                // Fase bertambah = gelombang bergerak ke kiri
                phase = (phase + dt * (TWO_PI / 1.1f) * speed) % TWO_PI
            }
        }
    }

    val progressColor = MaterialTheme.colorScheme.primary
    val trackColor = progressColor.copy(alpha = 0.25f)
    val endDotColor = progressColor.copy(alpha = 0.5f)

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(40.dp)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val insetPx = inset.toPx()
                    val widthPx = size.width.toFloat()
                    fun fractionAt(x: Float): Float =
                        ((x - insetPx) / (widthPx - insetPx * 2f)).coerceIn(0f, 1f)

                    var last = fractionAt(down.position.x)
                    currentOnScrubChange(last)
                    drag(down.id) { change ->
                        last = fractionAt(change.position.x)
                        currentOnScrubChange(last)
                    }
                    currentOnScrubEnd(last)
                }
            }
    ) {
        val baseline = size.height / 2f
        val insetPx = inset.toPx()
        val trackStart = insetPx
        val trackEnd = size.width - insetPx
        val progressX = trackStart + (trackEnd - trackStart) * display
        val waveLength = 36.dp.toPx()
        val sampleStep = 2.dp.toPx()
        val taper = 8.dp.toPx()
        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)

        fun waveY(x: Float): Float {
            val envelope = ((x - trackStart) / taper).coerceIn(0f, 1f)
            return baseline + sin((x / waveLength * TWO_PI + phase).toDouble()).toFloat() * amp * envelope
        }

        drawCircle(progressColor, 3.dp.toPx(), Offset(trackStart, baseline))

        if (progressX > trackStart) {
            val wavePath = Path().apply { moveTo(trackStart, waveY(trackStart)) }
            var x = trackStart
            while (x < progressX) {
                x = (x + sampleStep).coerceAtMost(progressX)
                wavePath.lineTo(x, waveY(x))
            }
            drawPath(wavePath, color = progressColor, style = stroke)
        }

        if (progressX < trackEnd) {
            drawLine(
                color = trackColor,
                start = Offset(progressX, baseline),
                end = Offset(trackEnd, baseline),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        drawCircle(progressColor, 7.dp.toPx(), Offset(progressX, baseline))
        drawCircle(endDotColor, 2.dp.toPx(), Offset(trackEnd, baseline))
    }
}
