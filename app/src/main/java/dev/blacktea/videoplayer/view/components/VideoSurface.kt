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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.PlayerView
import dev.blacktea.videoplayer.controller.SwipeVerdict

/** The video picture, with a transparent layer on top that reports taps, holds, pinches and drags. */
@OptIn(UnstableApi::class)
@Composable
fun VideoSurface(
    player: Player,
    onTap: (
        downX: Float,
        downY: Float,
        upX: Float,
        upTimeMs: Long,
        width: Float,
        height: Float,
        doubleTapTimeoutMs: Long,
        doubleTapSlop: Float,
    ) -> Boolean,
    canStartHold: (downX: Float, width: Float) -> Boolean,
    onHoldStart: () -> Unit,
    onHoldDrag: (rightFraction: Float) -> Unit,
    onHoldEnd: () -> Unit,
    canStartSeek: (downX: Float, width: Float, leftGestureInset: Float, rightGestureInset: Float) -> Boolean,
    seekVerdict: (totalX: Float, totalY: Float, touchSlop: Float) -> SwipeVerdict,
    onSeekStart: () -> Unit,
    onSeekDrag: (rightFraction: Float) -> Unit,
    onSeekEnd: () -> Unit,
    zoom: Float,
    panX: Float,
    panY: Float,
    onZoomGesture: (centroidX: Float, centroidY: Float, panX: Float, panY: Float, zoomChange: Float, width: Float, height: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    // The strips at the screen edges that the system keeps for its back gesture.
    val gestureInsets = WindowInsets.systemGestures
    val layoutDirection = LocalLayoutDirection.current
    // How far apart two taps may go down and still be a double tap. Compose's own configuration does not carry it.
    val context = LocalContext.current
    val doubleTapSlop = remember(context) { android.view.ViewConfiguration.get(context).scaledDoubleTapSlop.toFloat() }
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
            // The player outlives the activity, so a view that is gone must not stay attached to it.
            onRelease = { playerView -> playerView.player = null },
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
                // Reports each tap, with the system's double tap limits; the controller tells a tap from a double tap.
                // A double tap is consumed, so nothing else sees its second tap.
                .pointerInput(doubleTapSlop) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                        val isDoubleTap = onTap(
                            down.position.x, down.position.y, up.position.x, up.uptimeMillis,
                            size.width.toFloat(), size.height.toFloat(),
                            viewConfiguration.doubleTapTimeoutMillis, doubleTapSlop,
                        )
                        if (isDoubleTap) up.consume()
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, pan, zoomChange, _ ->
                        onZoomGesture(centroid.x, centroid.y, pan.x, pan.y, zoomChange, size.width.toFloat(), size.height.toFloat())
                    }
                }
                // A horizontal swipe seeks. The controller decides where one may start and which way a drag goes.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val left = gestureInsets.getLeft(this@pointerInput, layoutDirection).toFloat()
                        val right = gestureInsets.getRight(this@pointerInput, layoutDirection).toFloat()
                        if (!canStartSeek(down.position.x, size.width.toFloat(), left, right)) return@awaitEachGesture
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
                                    when (seekVerdict(total.x, total.y, viewConfiguration.touchSlop)) {
                                        SwipeVerdict.Undecided -> continue
                                        SwipeVerdict.Reject -> break
                                        SwipeVerdict.Seek -> {
                                            seeking = true
                                            onSeekStart()
                                        }
                                    }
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
                        if (!canStartHold(down.position.x, size.width.toFloat())) return@awaitEachGesture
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
