package dev.blacktea.videoplayer.view.components

import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView

/** Holding the right part of the screen starts the hold gesture: this is where it begins. */
private const val HOLD_ZONE_START = 0.5f

/** Two taps count as a double tap when they come this close together in time and place. */
private const val DOUBLE_TAP_WINDOW_MS = 300L
private const val DOUBLE_TAP_MAX_DISTANCE_PX = 100f

/** The video picture, with a transparent layer on top that reports taps, holds, pinches and drags. */
@Composable
fun VideoSurface(
    player: Player,
    onTap: () -> Unit,
    onHoldStart: () -> Unit,
    onHoldDrag: (rightFraction: Float) -> Unit,
    onHoldEnd: () -> Unit,
    zoom: Float,
    panX: Float,
    panY: Float,
    onZoomGesture: (centroidX: Float, centroidY: Float, panX: Float, panY: Float, zoomChange: Float, width: Float, height: Float) -> Unit,
    onDoubleTap: (x: Float, y: Float, width: Float, height: Float) -> Unit,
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
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onTap,
                )
                // Looks for two quick taps without consuming anything, so the clickable still gets every tap.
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
                            onDoubleTap(down.position.x, down.position.y, size.width.toFloat(), size.height.toFloat())
                        } else {
                            lastTapTime = up.uptimeMillis
                            lastTapPosition = down.position
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoomChange, _ ->
                        onZoomGesture(centroid.x, centroid.y, pan.x, pan.y, zoomChange, size.width.toFloat(), size.height.toFloat())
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
