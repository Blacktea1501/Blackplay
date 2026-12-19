package dev.blacktea.videoplayer.controller

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.blacktea.videoplayer.model.PlayerModel
import kotlin.math.abs
import kotlin.math.hypot

/**
 * Swiping across the picture seeks by a fixed time per screen width, however long the video is.
 * That keeps it precise on long videos, where the seek bar jumps over many frames per pixel.
 */
private const val SWIPE_SEEK_MS_PER_SCREEN = 60_000L

/** What a finger that went down on the picture is doing, judged by how far it has moved: see [Scrubber.swipeVerdict]. */
enum class SwipeVerdict {
    /** It has not moved far enough to tell. */
    Undecided,

    /** It moves sideways: a seek. */
    Seek,

    /** It moves up or down: not a seek. */
    Reject,
}

/**
 * Moving through the video by hand: dragging the seek bar and swiping across the picture. Both pause the video
 * and make the picture follow the finger. Reached as `controller.scrubber`. [isZoomedIn] is asked when a swipe
 * could start, and [interacted] restarts the controls' auto-hide countdown.
 */
class Scrubber internal constructor(
    private val model: PlayerModel,
    private val isZoomedIn: () -> Boolean,
    private val interacted: () -> Unit,
) {
    /** True while the seek bar or a swipe on the picture is being dragged. */
    var scrubbing by mutableStateOf(false)
        private set

    /** Where the drag is, as a share of the video's length. */
    var scrubFraction by mutableFloatStateOf(0f)
        private set

    /** While a swipe on the picture seeks: how far it has moved the position, in milliseconds (negative is back). Otherwise null. */
    var swipeSeekDeltaMs by mutableStateOf<Long?>(null)
        private set

    private var swipeSeekStartMs = 0L
    private var wasPlayingBeforeScrub = false

    /** The position the seek bar should show: the drag position while dragging. */
    val displayedPositionMs: Long
        get() = if (scrubbing) (scrubFraction * model.durationMs).toLong() else model.positionMs

    /**
     * Whether a finger that went down at [downX] on a picture [width] pixels wide may start a swipe seek. Not while zoomed
     * in, where a drag moves the picture, and not in the strips at the left and right edge that the system keeps for its
     * back gesture: [leftGestureInset] and [rightGestureInset] are their widths in pixels, 0 with button navigation.
     */
    fun canStartSwipeSeek(downX: Float, width: Float, leftGestureInset: Float, rightGestureInset: Float): Boolean =
        !isZoomedIn() && downX >= leftGestureInset && downX <= width - rightGestureInset

    /** Tells a seek swipe from other drags: [totalX] and [totalY] are how far the finger moved since it went down, and [touchSlop] is the distance below which it has not really moved. */
    fun swipeVerdict(totalX: Float, totalY: Float, touchSlop: Float): SwipeVerdict = when {
        hypot(totalX, totalY) < touchSlop -> SwipeVerdict.Undecided
        abs(totalX) > abs(totalY) -> SwipeVerdict.Seek
        else -> SwipeVerdict.Reject
    }

    /** A horizontal swipe on the picture began. It works like dragging the seek bar: the video pauses and follows the finger. */
    fun onSwipeSeekStarted() {
        // The position is only kept current while the controls show.
        model.refreshProgress()
        swipeSeekStartMs = model.positionMs
        swipeSeekDeltaMs = 0L
        begin(exact = true)
    }

    /** [rightFraction] is how far the finger moved right from where the swipe began, as a share of the screen width. */
    fun onSwipeSeekDragged(rightFraction: Float) {
        if (swipeSeekDeltaMs == null) return
        val duration = model.durationMs
        if (duration <= 0L) return
        val target = (swipeSeekStartMs + (rightFraction * SWIPE_SEEK_MS_PER_SCREEN).toLong()).coerceIn(0L, duration)
        swipeSeekDeltaMs = target - swipeSeekStartMs
        onScrubChanged(target.toFloat() / duration)
    }

    fun onSwipeSeekEnded() {
        if (swipeSeekDeltaMs == null) return
        swipeSeekDeltaMs = null
        onScrubFinished()
    }

    /** The video pauses while the bar is dragged, and the picture follows the finger. */
    fun onScrubStarted() = begin(exact = false)

    fun onScrubChanged(fraction: Float) {
        interacted()
        scrubFraction = fraction
        model.seekTo((fraction * model.durationMs).toLong())
    }

    /** Scrubbing mode off, one last frame-exact seek to where the finger let go, then the video carries on if it was playing. */
    fun onScrubFinished() {
        interacted()
        model.changeScrubbingMode(false)
        model.seekTo((scrubFraction * model.durationMs).toLong())
        scrubbing = false
        if (wasPlayingBeforeScrub && !model.hasEnded) model.play()
        wasPlayingBeforeScrub = false
    }

    /** Drops a drag in progress without seeking, for when the video closes. */
    internal fun cancel() {
        scrubbing = false
        swipeSeekDeltaMs = null
        wasPlayingBeforeScrub = false
        model.changeScrubbingMode(false)
    }

    private fun begin(exact: Boolean) {
        interacted()
        scrubbing = true
        wasPlayingBeforeScrub = model.isPlaying
        model.pause()
        // Scrubbing mode makes seeks quick enough to keep up with a drag.
        model.changeScrubbingMode(true, exact)
    }
}
