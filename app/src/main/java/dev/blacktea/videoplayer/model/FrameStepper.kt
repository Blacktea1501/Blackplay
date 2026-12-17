package dev.blacktea.videoplayer.model

import android.media.MediaFormat
import android.os.Handler
import android.os.Looper
import androidx.media3.common.Format
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.video.VideoFrameMetadataListener
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.roundToLong

private const val FALLBACK_FPS = 30f

/**
 * Steps an [ExoPlayer] one frame at a time.
 *
 * Forward: plays until the next frame is rendered, then pauses. This needs no seek, so the
 * decoder keeps running and a step is fast, even for codecs that decode slowly.
 *
 * Backward: an exact seek of one frame duration. This restarts decoding at the previous
 * keyframe, so it is slower. The position is tracked as a double because frame durations
 * such as 33.33 ms don't fit in whole milliseconds.
 *
 * Call from the main thread only.
 */
class FrameStepper(private val player: ExoPlayer) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private val framesToPlay = AtomicInteger(0)

    @Volatile
    private var lastRenderedPtsMs = Double.NaN

    private var cursorMs = 0.0
    private var lastTargetMs = Long.MIN_VALUE

    private val frameListener = VideoFrameMetadataListener {
        presentationTimeUs: Long, _: Long, _: Format, _: MediaFormat? ->
        lastRenderedPtsMs = presentationTimeUs / 1000.0
        // Runs on the playback thread: only count here, and pause on the main thread.
        if (framesToPlay.get() > 0 && framesToPlay.decrementAndGet() == 0) {
            mainHandler.post { player.pause() }
        }
    }

    init {
        player.setSeekParameters(SeekParameters.EXACT)
        player.setVideoFrameMetadataListener(frameListener)
        player.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady) framesToPlay.set(0)
            }
        })
    }

    fun step(forward: Boolean) {
        if (forward) stepForward() else stepBackward()
    }

    /**
     * Drops forward steps that were requested but not yet shown. Call when the position jumps
     * or another video opens: otherwise the next frame to render would count as a step and
     * pause the player.
     */
    fun cancelPendingSteps() {
        framesToPlay.set(0)
    }

    private fun stepForward() {
        if (player.playbackState == Player.STATE_ENDED) return
        framesToPlay.incrementAndGet()
        player.play()
    }

    private fun stepBackward() {
        framesToPlay.set(0)
        player.pause()

        val fps = player.videoFormat?.frameRate?.takeIf { it > 0f } ?: FALLBACK_FPS
        val frameMs = 1000.0 / fps

        // Start from the last frame that was rendered, or from the position if the user
        // scrubbed since our last step.
        val renderedMs = lastRenderedPtsMs
        if (lastTargetMs == Long.MIN_VALUE || abs(player.currentPosition - lastTargetMs) > frameMs) {
            cursorMs = if (renderedMs.isNaN() || abs(player.currentPosition - renderedMs) > frameMs) {
                player.currentPosition.toDouble()
            } else {
                renderedMs
            }
        }

        cursorMs = (cursorMs - frameMs).coerceAtLeast(0.0)
        lastTargetMs = cursorMs.roundToLong()
        player.seekTo(lastTargetMs)
    }
}
