package com.redmcid.musicplayer.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.redmcid.musicplayer.R
import com.redmcid.musicplayer.data.Song
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NowPlayingSheet(
    song: Song,
    playing: Boolean,
    position: Long,
    duration: Long,
    onDismiss: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit
) {
    var hasArtwork by remember(song.artworkUri) { mutableStateOf(false) }
    // Posisi saat jari sedang menggeser, dan posisi sementara setelah dilepas
    // sampai pemutar menyusul, supaya thumb tidak melompat balik
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    var pendingFraction by remember { mutableStateOf<Float?>(null) }
    val playbackFraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val shownFraction = scrubFraction ?: pendingFraction ?: playbackFraction
    val shownMs = if (duration > 0) (shownFraction * duration).toLong() else position

    LaunchedEffect(pendingFraction) {
        if (pendingFraction != null) {
            delay(1200)
            pendingFraction = null
        }
    }

    BackHandler(onBack = onDismiss)

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        Column(
            modifier = Modifier.fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close_player),
                            tint = Color.White
                        )
                    }
                }
                Text(
                    stringResource(R.string.now_playing),
                    modifier = Modifier.weight(1f).padding(end = 52.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(Modifier.weight(0.6f))

            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .shadow(
                        elevation = 15.dp,
                        shape = RoundedCornerShape(28.dp),
                        ambientColor = Color.Black.copy(alpha = 0.4f),
                        spotColor = Color.Black.copy(alpha = 0.4f)
                    )
                    .clip(RoundedCornerShape(28.dp))
            ) {
                if (!hasArtwork) FallbackArt(Modifier.fillMaxSize())
                AsyncImage(
                    model = song.artworkUri,
                    contentDescription = song.album.ifBlank { song.title },
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onSuccess = { hasArtwork = true },
                    onError = { hasArtwork = false }
                )
            }

            Spacer(Modifier.height(24.dp))
            Column(Modifier.fillMaxWidth()) {
                Text(
                    song.title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    song.artist.ifBlank { stringResource(R.string.unknown_artist) },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                )
            }

            Spacer(Modifier.height(20.dp))
            WavySeekBar(
                shownFraction = shownFraction,
                isPlaying = playing,
                isScrubbing = scrubFraction != null,
                onScrubChange = { scrubFraction = it },
                onScrubEnd = { fraction ->
                    scrubFraction = null
                    pendingFraction = fraction
                    if (duration > 0) onSeek((duration * fraction).toLong())
                }
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TimeChip(formatPlayerTime(shownMs))
                TimeChip(formatPlayerTime(duration))
            }

            Spacer(Modifier.weight(1f))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SideButton(
                    icon = Icons.Rounded.SkipPrevious,
                    label = stringResource(R.string.previous),
                    shape = RoundedCornerShape(topStart = 40.dp, bottomStart = 40.dp, topEnd = 16.dp, bottomEnd = 16.dp),
                    onClick = onPrevious
                )
                Surface(
                    onClick = onToggle,
                    shape = RoundedCornerShape(32.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(width = 120.dp, height = 88.dp)
                        .shadow(
                            elevation = 15.dp,
                            shape = RoundedCornerShape(32.dp),
                            ambientColor = Color.Black.copy(alpha = 0.4f),
                            spotColor = Color.Black.copy(alpha = 0.4f)
                        )
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
                SideButton(
                    icon = Icons.Rounded.SkipNext,
                    label = stringResource(R.string.next),
                    shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp, topEnd = 40.dp, bottomEnd = 40.dp),
                    onClick = onNext
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun WavySeekBar(
    shownFraction: Float,
    isPlaying: Boolean,
    isScrubbing: Boolean,
    onScrubChange: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit
) {
    val density = LocalDensity.current
    val ampPx = with(density) { 4.dp.toPx() }
    val inset = 9.dp

    // Callback selalu dibaca versi terbaru, tanpa me-restart gesture saat recompose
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

    // Gelombang meredam saat digeser atau dijeda, dan kembali saat dilepas
    val amplitude by animateFloatAsState(
        targetValue = if (isPlaying && !isScrubbing) ampPx else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "wave amplitude"
    )

    // Thumb membesar saat ditekan, lalu memantul saat dilepas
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
        val insetPx = inset.toPx()
        val trackStart = insetPx
        val trackEnd = size.width - insetPx
        val progressX = trackStart + (trackEnd - trackStart) * shownFraction
        val waveLength = 36.dp.toPx()
        val sampleStep = 2.dp.toPx()
        val taper = 8.dp.toPx()
        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)

        fun waveY(x: Float): Float {
            val envelope = ((x - trackStart) / taper).coerceIn(0f, 1f)
            return baseline + sin((x / waveLength * 2 * PI + phase).toDouble()).toFloat() * amplitude * envelope
        }

        drawCircle(color = progressColor, radius = 3.dp.toPx(), center = Offset(trackStart, baseline))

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

        drawCircle(
            color = progressColor,
            radius = 7.dp.toPx() * thumbScale,
            center = Offset(progressX, baseline)
        )
        drawCircle(color = endDotColor, radius = 2.dp.toPx(), center = Offset(trackEnd, baseline))
    }
}

@Composable
private fun FallbackArt(modifier: Modifier = Modifier) {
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

@Composable
private fun TimeChip(text: String) {
    Surface(
        shape = RoundedCornerShape(percent = 50),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SideButton(icon: ImageVector, label: String, shape: Shape, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = shape,
        color = MaterialTheme.colorScheme.secondary,
        modifier = Modifier
            .size(width = 72.dp, height = 68.dp)
            .shadow(
                elevation = 15.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.4f),
                spotColor = Color.Black.copy(alpha = 0.4f)
            )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(32.dp))
        }
    }
}

private fun formatPlayerTime(milliseconds: Long): String {
    if (milliseconds <= 0) return "0:00"
    val seconds = milliseconds / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
