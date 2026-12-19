package com.redmcid.musicplayer.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.roundToInt

// Scrollbar di sisi kanan daftar: thumb mengikuti posisi, muncul saat digulir,
// dan bisa diseret untuk loncat ke bagian tertentu
@Composable
fun ListScrollbar(
    state: LazyListState,
    total: Int,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var trackHeightPx by remember { mutableFloatStateOf(0f) }
    var dragging by remember { mutableStateOf(false) }

    val visible = state.layoutInfo.visibleItemsInfo.size
    val showTrack = total > visible
    val active = showTrack && (state.isScrollInProgress || dragging)

    val alpha by animateFloatAsState(
        targetValue = if (active) 0.85f else 0f,
        animationSpec = tween(durationMillis = if (active) 100 else 700),
        label = "scrollbar alpha"
    )

    val ratio = if (total > 0) visible.toFloat() / total else 1f
    val maxIndex = (total - visible).coerceAtLeast(1)
    val offsetFraction = (state.firstVisibleItemIndex.toFloat() / maxIndex).coerceIn(0f, 1f)
    val minThumbPx = with(density) { 40.dp.toPx() }
    val thumbPx = max(trackHeightPx * ratio, minThumbPx)
    val travelPx = (trackHeightPx - thumbPx).coerceAtLeast(0f)
    val thumbOffsetPx = travelPx * offsetFraction
    val thumbHeightDp = with(density) { thumbPx.toDp() }

    Box(
        modifier
            .fillMaxHeight()
            .width(16.dp)
            .onSizeChanged { trackHeightPx = it.height.toFloat() }
            .pointerInput(total) {
                detectVerticalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                    onVerticalDrag = { change, _ ->
                        val fraction = (change.position.y / size.height).coerceIn(0f, 1f)
                        val index = (fraction * (total - 1)).roundToInt()
                        scope.launch { state.scrollToItem(index) }
                    }
                )
            }
    ) {
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(0, thumbOffsetPx.roundToInt()) }
                .width(4.dp)
                .height(thumbHeightDp)
                .alpha(alpha)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary)
        )
    }
}
