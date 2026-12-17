package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.util.formatTime
import kotlin.math.roundToInt

private val TrackHeight = 3.dp
private val ThumbSize = 12.dp
private val PreviewGap = 28.dp

/**
 * Seek bar with the elapsed and total time at its ends.
 *
 * Drawn by hand because the Material slider's track is too thick to restyle.
 * While [scrubbing], a [FramePreviewPopup] floats above the thumb.
 */
@Composable
fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    scrubbing: Boolean,
    previewFrame: ImageBitmap?,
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
            if (scrubbing) {
                // Zero-size anchor: the popup is placed above the thumb without changing the bar's size.
                Box(
                    Modifier.layout { measurable, _ ->
                        val popup = measurable.measure(Constraints())
                        val x = (fraction * widthPx - popup.width / 2f)
                            .coerceIn(0f, (widthPx - popup.width).toFloat().coerceAtLeast(0f))
                        layout(0, 0) {
                            popup.place(x.roundToInt(), -popup.height - PreviewGap.roundToPx())
                        }
                    },
                ) {
                    FramePreviewPopup(frame = previewFrame, positionMs = positionMs)
                }
            }
        }
        Text(formatTime(durationMs), color = Color.White, style = labelStyle)
    }
}
