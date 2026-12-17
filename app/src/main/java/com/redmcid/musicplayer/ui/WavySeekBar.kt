package com.redmcid.musicplayer.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun WavySeekBar(
    shownFraction: Float,
    isPlaying: Boolean,
    isScrubbing: Boolean,
    onScrubChange: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit
) {
    val ampPx = with(LocalDensity.current) { 4.dp.toPx() }
    val inset = 9.dp

    val currentOnScrubChange by rememberUpdatedState(onScrubChange)
    val currentOnScrubEnd by rememberUpdatedState(onScrubEnd)

    val transition = rememberInfiniteTransition(label = "wave")
    val animatedPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(animation = tween(1100, easing = LinearEasing)),
        label = "wave phase"
    )
    val phase = if (isPlaying) animatedPhase else 0f

    val amplitude by animateFloatAsState(
        targetValue = if (isPlaying && !isScrubbing) ampPx else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "wave amplitude"
    )

    val thumbScale by animateFloatAsState(
        targetValue = if (isScrubbing) 1.45f else 1f,
        animationSpec = if (isScrubbing) {
            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)
        },
        label = "thumb scale"
    )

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
        val trackStart = inset.toPx()
        val trackEnd = size.width - inset.toPx()
        val progressX = trackStart + (trackEnd - trackStart) * shownFraction
        val waveLength = 36.dp.toPx()
        val sampleStep = 2.dp.toPx()
        val taper = 8.dp.toPx()
        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)

        fun waveY(x: Float): Float {
            val envelope = ((x - trackStart) / taper).coerceIn(0f, 1f)
            return baseline + sin((x / waveLength * 2 * PI + phase).toDouble()).toFloat() * amplitude * envelope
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

        drawCircle(progressColor, 7.dp.toPx() * thumbScale, Offset(progressX, baseline))
        drawCircle(endDotColor, 2.dp.toPx(), Offset(trackEnd, baseline))
    }
}
