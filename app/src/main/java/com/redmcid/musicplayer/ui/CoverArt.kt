package com.redmcid.musicplayer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlin.math.max

@Composable
fun CoverArt(
    data: Any?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    radius: Dp = 22.dp,
    iconSize: Dp = 26.dp
) {
    val context = LocalContext.current
    // Ambil dari cache dulu, jadi langsung pas tanpa menunggu analisis
    var fit by remember(data) { mutableStateOf(CoverFitCache.get(data) ?: CoverFit()) }
    var frameWidthPx by remember { mutableStateOf(0f) }
    var hasArtwork by remember(data) { mutableStateOf(false) }

    LaunchedEffect(data) {
        fit = CoverFitCache.get(data) ?: runCatching { analyzeCover(context, data) }
            .getOrDefault(CoverFit())
            .also { CoverFitCache.put(data, it) }
    }

    Box(
        modifier
            .onSizeChanged { frameWidthPx = it.width.toFloat() }
            .clip(RoundedCornerShape(radius))
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = data,
            contentDescription = contentDescription,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = fit.zoom
                    scaleX = s
                    scaleY = s
                    translationX = -s * (fit.centerX - 0.5f) * frameWidthPx * max(1f, fit.aspect)
                    translationY = -s * (fit.centerY - 0.5f) * frameWidthPx * max(1f, 1f / fit.aspect)
                },
            contentScale = ContentScale.Crop,
            onSuccess = { hasArtwork = true },
            onError = { hasArtwork = false }
        )
        if (!hasArtwork) {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                modifier = Modifier.size(iconSize),
                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
            )
        }
    }
}
