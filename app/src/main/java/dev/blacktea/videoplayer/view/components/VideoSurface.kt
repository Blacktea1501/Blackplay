package dev.blacktea.videoplayer.view.components

import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import kotlin.math.abs

/** Holding the right part of the screen starts the hold gesture: this is where it begins. */
private const val HOLD_ZONE_START = 0.5f

/** A swipe that starts this close to the left or right edge never seeks, so the system back gesture still works. */
private val SEEK_EDGE_DEADZONE = 40.dp

/** Two taps count as a double tap when they come this close together in time and place. */
private const val DOUBLE_TAP_WINDOW_MS = 300L
private const val DOUBLE_TAP_MAX_DISTANCE_PX = 100f

/** The video picture, with a transparent layer on top that reports taps, holds, pinches and drags. */
@OptIn(UnstableApi::class)
@Composable
fun VideoSurface(
    player: Player,
    onTap: (x: Float, width: Float) -> Unit,
    onHoldStart: () -> Unit,
    onHoldDrag: (rightFraction: Float) -> Unit,
    onHoldEnd: () -> Unit,
    seekEnabled: Boolean,
    onSeekStart: () -> Unit,
    onSeekDrag: (rightFraction: Float) -> Unit,
    onSeekEnd: () -> Unit,
    zoom: Float,
    panX: Float,
    panY: Float,
    onZoomGesture: (centroidX: Float, centroidY: Float, panX: Float, panY: Float, zoomChange: Float, width: Float, height: Float) -> Unit,
    onDoubleTap: (x: Float, width: Float, height: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                PlayerView(context).apply {
                    this.player = player
                    useController = false // we draw our own controls
                    setShutterBackgroundColor(android.graphics.Color.BLACK)
                    setBackgroundColor(android.graphics.Color.BLACK)
                    // The zoomed picture reaches past the edges of its own view.
                    clipChildren = false
                    (videoSurfaceView?.parent as? ViewGroup)?.clipChildren = false
                }
            },
            update = { playerView ->
                // Moves the video surface itself: a transform on the Compose layer would leave it behind.
                playerView.videoSurfaceView?.apply {
                    scaleX = zoom
                    scaleY = zoom
                    translationX = panX
                    translationY = panY
                }
            },
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                // Tells a tap from a double tap. The first tap is reported as a tap, the second one only as a double tap.
                .pointerInput(Unit) {
                    var lastTapTime = 0L
                    var lastTapPosition = Offset.Zero
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                        val isSecondTap = up.uptimeMillis - lastTapTime <= DOUBLE_TAP_WINDOW_MS &&
                            (down.position - lastTapPosition).getDistance() <= DOUBLE_TAP_MAX_DISTANCE_PX
                        if (isSecondTap) {
                            lastTapTime = 0L
                            onDoubleTap(up.position.x, size.width.toFloat(), size.height.toFloat())
                            up.consume()
                        } else {
                            lastTapTime = up.uptimeMillis
                            lastTapPosition = down.position
                            onTap(up.position.x, size.width.toFloat())
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoomChange, _ ->
                        onZoomGesture(centroid.x, centroid.y, pan.x, pan.y, zoomChange, size.width.toFloat(), size.height.toFloat())
                    }
                }
                // A horizontal swipe seeks. It ignores pinches and vertical drags, and stays off while zoomed in, where a drag moves the picture.
                .pointerInput(seekEnabled) {
                    if (!seekEnabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        // A swipe that starts at the screen edge belongs to the system back gesture.
                        val edge = SEEK_EDGE_DEADZONE.toPx()
                        if (down.position.x < edge || down.position.x > size.width - edge) return@awaitEachGesture
                        var total = Offset.Zero
                        var seeking = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed || event.changes.count { it.pressed } > 1) break
                                if (!seeking && change.isConsumed) break
                                total += change.positionChange()
                                if (!seeking) {
                                    if (total.getDistance() < viewConfiguration.touchSlop) continue
                                    if (abs(total.x) <= abs(total.y)) break
                                    seeking = true
                                    onSeekStart()
                                }
                                change.consume()
                                onSeekDrag(total.x / size.width)
                            }
                        } finally {
                            if (seeking) onSeekEnd()
                        }
                    }
                }
                // Last, so that it sees events first and can consume a hold, which stops the others.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (down.position.x < size.width * HOLD_ZONE_START) return@awaitEachGesture
                        val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                        longPress.consume()
                        onHoldStart()
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                change.consume()
                                if (!change.pressed) break
                                onHoldDrag((change.position.x - down.position.x) / size.width)
                            }
                        } finally {
                            onHoldEnd()
                        }
                    }
                },
        )
    }
}
