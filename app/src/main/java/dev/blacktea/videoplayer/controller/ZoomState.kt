package dev.blacktea.videoplayer.controller

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import dev.blacktea.videoplayer.model.PlayerModel

// Zoom: 1 is the whole video in view. Double-tapping zooms until the picture fills the view.
private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 8f

/**
 * How far the picture is zoomed in and moved, and the rules for pinching, dragging and double tapping it.
 * Reached as `controller.zoom`. A double tap comes in through [PictureTaps], which tells it from a tap.
 */
class ZoomState internal constructor(private val model: PlayerModel) {
    /** How far the video is zoomed in. 1 is the normal, whole picture. */
    var scale by mutableFloatStateOf(MIN_ZOOM)
        private set

    /** How far the zoomed picture is moved from the center, in pixels. */
    var panX by mutableFloatStateOf(0f)
        private set
    var panY by mutableFloatStateOf(0f)
        private set

    val isZoomedIn: Boolean
        get() = scale > MIN_ZOOM

    /**
     * A pinch or drag on the picture. The point under the fingers stays under the fingers.
     * Positions are in pixels, relative to the top left of the view, which is [width] by [height].
     */
    fun onGesture(
        centroidX: Float,
        centroidY: Float,
        panChangeX: Float,
        panChangeY: Float,
        zoomChange: Float,
        width: Float,
        height: Float,
    ) {
        apply(scale * zoomChange, centroidX, centroidY, panChangeX, panChangeY, width, height)
    }

    /**
     * Double tap: the picture grows, centered, until it fills the whole view (the parts that
     * stick out are cut off). Another double tap returns to the normal, whole picture.
     */
    internal fun onDoubleTapped(width: Float, height: Float) {
        if (isZoomedIn) {
            reset()
            return
        }
        val videoAspect = model.videoAspectRatio ?: return
        val viewAspect = width / height
        // Whichever way the picture is letterboxed, this scales its short side up to the view.
        val fillZoom = maxOf(videoAspect / viewAspect, viewAspect / videoAspect)
        apply(fillZoom, width / 2, height / 2, 0f, 0f, width, height)
    }

    /** Back to the normal, whole picture, for a new video or the floating window. */
    internal fun reset() {
        scale = MIN_ZOOM
        panX = 0f
        panY = 0f
    }

    private fun apply(
        requestedZoom: Float,
        centroidX: Float,
        centroidY: Float,
        panChangeX: Float,
        panChangeY: Float,
        width: Float,
        height: Float,
    ) {
        val newZoom = requestedZoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val ratio = newZoom / scale
        // Offsets are measured from the center of the view, and the zoom also scales around it.
        val fromCenterX = centroidX - width / 2
        val fromCenterY = centroidY - height / 2
        // The picture may be moved only as far as its edges reach the edges of the view.
        val limitX = (newZoom - 1f) * width / 2
        val limitY = (newZoom - 1f) * height / 2
        panX = (fromCenterX - ratio * (fromCenterX - panX) + panChangeX).coerceIn(-limitX, limitX)
        panY = (fromCenterY - ratio * (fromCenterY - panY) + panChangeY).coerceIn(-limitY, limitY)
        scale = newZoom
    }
}
