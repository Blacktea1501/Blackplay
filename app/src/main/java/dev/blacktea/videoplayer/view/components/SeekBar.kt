package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import dev.blacktea.videoplayer.util.formatTime
import kotlin.math.roundToInt

private val TrackHeight = 3.dp
private val ThumbSize = 12.dp

/**
 * Seek bar with the elapsed and total time at its ends.
 *
 * Drawn by hand because the Material slider's track is too thick to restyle.
 * Dragging it moves the video itself, so there is no separate preview.
 */
@Composable
fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    onScrubStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = durationMs > 0
    val fraction = if (enabled) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    var widthPx by remember { mutableIntStateOf(1) }
    val thumbSizePx = with(LocalDensity.current) { ThumbSize.toPx() }
    fun fractionAt(x: Float) = (x / widthPx).coerceIn(0f, 1f)

    val labelStyle = MaterialTheme.typography.labelMedium
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Text(formatTime(positionMs), color = Color.White, style = labelStyle)
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp)
                .height(40.dp)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        onScrubStart()
                        onScrub(fractionAt(offset.x))
                        onScrubEnd()
                    }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            onScrubStart()
                            onScrub(fractionAt(offset.x))
                        },
                        onDragEnd = onScrubEnd,
                        onDragCancel = onScrubEnd,
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            onScrub(fractionAt(change.position.x))
                        },
                    )
                },
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(TrackHeight)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.3f)),
            )
            Box(
                Modifier
                    .fillMaxWidth(fraction)
                    .height(TrackHeight)
                    .clip(CircleShape)
                    .background(Color.White),
            )
            if (enabled) {
                Box(
                    Modifier
                        .offset { IntOffset((fraction * widthPx - thumbSizePx / 2).roundToInt(), 0) }
                        .size(ThumbSize)
                        .background(Color.White, CircleShape),
                )
            }
        }
        Text(formatTime(durationMs), color = Color.White, style = labelStyle)
    }
}
