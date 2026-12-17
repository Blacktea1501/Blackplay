package dev.blacktea.videoplayer.controller

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.blacktea.videoplayer.model.PlayerModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val PROGRESS_POLL_MS = 100L

/**
 * The controller: turns user actions from the view into changes on the [PlayerModel].
 *
 * It also holds the state of the interaction itself (controls shown, seek bar being dragged,
 * preview frame), which belongs to neither the video nor the drawing code.
 * The view calls the `on...` functions and only reads the state.
 */
class PlayerController(
    private val model: PlayerModel,
    private val scope: CoroutineScope,
) {
    var controlsVisible by mutableStateOf(true)
        private set
    var scrubbing by mutableStateOf(false)
        private set
    var scrubFraction by mutableFloatStateOf(0f)
        private set
    var previewFrame by mutableStateOf<Bitmap?>(null)
        private set
    var speedMenuVisible by mutableStateOf(false)
        private set

    private var previewJob: Job? = null

    /** The position the seek bar should show: the drag position while dragging. */
    val displayedPositionMs: Long
        get() = if (scrubbing) (scrubFraction * model.durationMs).toLong() else model.positionMs

    init {
        // Keeps the model's position current, but only while someone can see it.
        scope.launch {
            while (isActive) {
                if (controlsVisible && model.videoUri != null) model.refreshProgress()
                delay(PROGRESS_POLL_MS)
            }
        }
    }

    fun onVideoPicked(uri: Uri) = model.open(uri)

    fun onSurfaceTapped() {
        controlsVisible = !controlsVisible
    }

    fun onPlayPauseClicked() = model.togglePlayPause()

    fun onLoopClicked() = model.toggleLoop()

    fun onStepClicked(forward: Boolean) = model.stepFrame(forward)

    fun onSpeedButtonClicked() {
        speedMenuVisible = !speedMenuVisible
    }

    fun onSpeedMenuDismissed() {
        speedMenuVisible = false
    }

    fun onSpeedSelected(speed: Float) {
        model.changePlaybackSpeed(speed)
        speedMenuVisible = false
    }

    fun onScrubStarted() {
        scrubbing = true
        previewFrame = null
    }

    fun onScrubChanged(fraction: Float) {
        scrubFraction = fraction
        // A newer position replaces the previous request.
        previewJob?.cancel()
        previewJob = scope.launch {
            model.previewFrameAt((fraction * model.durationMs).toLong())?.let { previewFrame = it }
        }
    }

    /** The video only seeks on release; during the drag the preview shows the target. */
    fun onScrubFinished() {
        previewJob?.cancel()
        model.seekTo((scrubFraction * model.durationMs).toLong())
        scrubbing = false
    }
}
