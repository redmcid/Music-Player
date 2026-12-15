package com.redmcid.musicplayer.ui

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import coil.compose.AsyncImage
import com.redmcid.musicplayer.R
import com.redmcid.musicplayer.data.Song
import kotlin.math.PI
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
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        val surfaceColor = MaterialTheme.colorScheme.surface
        SideEffect {
            dialogWindow?.let { window ->
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
                window.statusBarColor = Color.TRANSPARENT
                window.navigationBarColor = Color.TRANSPARENT
            }
        }
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = surfaceColor
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 28.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.close_player))
                    }
                    Text(
                        stringResource(R.string.now_playing),
                        modifier = Modifier.weight(1f).padding(end = 48.dp),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Spacer(Modifier.weight(0.55f))
                Box(
                    Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    if (!hasArtwork) {
                        Icon(
                            Icons.Rounded.MusicNote,
                            contentDescription = null,
                            modifier = Modifier.size(96.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    AsyncImage(
                        model = song.artworkUri,
                        contentDescription = song.album.ifBlank { song.title },
                        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(28.dp)),
                        contentScale = ContentScale.Crop,
                        onSuccess = { hasArtwork = true },
                        onError = { hasArtwork = false }
                    )
                }
                Spacer(Modifier.height(34.dp))
                Column(Modifier.fillMaxWidth()) {
                    Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(song.artist.ifBlank { stringResource(R.string.unknown_artist) }, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(24.dp))
                WavySeekBar(
                    position = position,
                    duration = duration,
                    playing = playing,
                    onSeek = onSeek
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(formatPlayerTime(position), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                    Text(formatPlayerTime(duration), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                }
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.previous))
                    }
                    Surface(
                        onClick = onToggle,
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(width = 92.dp, height = 68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(if (playing) R.string.pause else R.string.play),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.next))
                    }
                }
                Spacer(Modifier.weight(0.8f))
            }
        }
    }
}

@Composable
private fun WavySeekBar(position: Long, duration: Long, playing: Boolean, onSeek: (Long) -> Unit) {
    val phase = if (playing) {
        val transition = rememberInfiniteTransition(label = "wave")
        val animatedPhase by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(1100, easing = LinearEasing)
            ),
            label = "wave phase"
        )
        animatedPhase
    } else {
        0f
    }
    val density = LocalDensity.current
    val targetAmplitude = with(density) { if (playing) 4.dp.toPx() else 0f }
    val amplitude by animateFloatAsState(
        targetValue = targetAmplitude,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
        label = "wave amplitude"
    )
    val progress = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    val progressColor = MaterialTheme.colorScheme.primary
    val trackColor = progressColor.copy(alpha = 0.25f)
    val endDotColor = progressColor.copy(alpha = 0.5f)
    Canvas(
        Modifier.fillMaxWidth().height(40.dp).pointerInput(duration) {
            detectTapGestures { point ->
                val trackInset = 9.dp.toPx()
                if (duration > 0 && size.width > trackInset * 2f) {
                    val fraction = ((point.x - trackInset) / (size.width - trackInset * 2f)).coerceIn(0f, 1f)
                    onSeek((duration * fraction).toLong())
                }
            }
        }
    ) {
        val baseline = size.height / 2f
        val trackInset = 9.dp.toPx()
        val trackStart = trackInset
        val trackEnd = size.width - trackInset
        val progressX = trackStart + (trackEnd - trackStart) * progress
        val waveLength = 36.dp.toPx()
        val sampleStep = 2.dp.toPx()
        val taper = 8.dp.toPx()
        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)

        // Ujung kiri gelombang dikerucutkan agar menyambung ke titik awal.
        // Ujung kanan dibiarkan penuh karena sudah tertutup thumb.
        fun waveY(x: Float): Float {
            val envelope = ((x - trackStart) / taper).coerceIn(0f, 1f)
            return baseline + sin((x / waveLength * 2 * PI + phase).toDouble()).toFloat() * amplitude * envelope
        }

        // Titik awal di kiri
        drawCircle(
            color = progressColor,
            radius = 3.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(trackStart, baseline)
        )

        // Bagian yang sudah diputar: bergelombang dari titik awal sampai thumb
        if (progressX > trackStart) {
            val wavePath = Path().apply { moveTo(trackStart, waveY(trackStart)) }
            var x = trackStart
            while (x < progressX) {
                x = (x + sampleStep).coerceAtMost(progressX)
                wavePath.lineTo(x, waveY(x))
            }
            drawPath(wavePath, color = progressColor, style = stroke)
        }

        // Bagian yang belum diputar: garis datar
        if (progressX < trackEnd) {
            drawLine(
                color = trackColor,
                start = androidx.compose.ui.geometry.Offset(progressX, baseline),
                end = androidx.compose.ui.geometry.Offset(trackEnd, baseline),
                strokeWidth = 4.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Thumb: lingkaran yang diam di garis tengah
        drawCircle(
            color = progressColor,
            radius = 7.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(progressX, baseline)
        )

        // Titik akhir di kanan
        drawCircle(
            color = endDotColor,
            radius = 2.dp.toPx(),
            center = androidx.compose.ui.geometry.Offset(trackEnd, baseline)
        )
    }
}

private fun formatPlayerTime(milliseconds: Long): String {
    if (milliseconds <= 0) return "0:00"
    val seconds = milliseconds / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
