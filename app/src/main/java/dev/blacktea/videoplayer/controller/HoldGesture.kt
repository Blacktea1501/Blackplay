package dev.blacktea.videoplayer.controller

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.blacktea.videoplayer.model.PlayerModel
import kotlin.math.roundToInt

// Hold-to-fast-forward: starts at the base speed; dragging right raises it, in 0.1 steps, to the max.
private const val HOLD_BASE_SPEED = 2f
private const val HOLD_MAX_SPEED = 4f
private const val HOLD_STEPS_PER_UNIT = 10f // steps of 0.1

/** Dragging right this share of the screen width goes from the base speed to the max speed. */
private const val HOLD_DRAG_RANGE = 0.3f

/** Holding starts only in the right part of the screen, from this share of the width on. */
private const val HOLD_ZONE_START = 0.5f

/** The temporary fast speed while the screen is held. Reached as `controller.hold`. [interacted] restarts the controls' auto-hide countdown. */
class HoldGesture internal constructor(
    private val model: PlayerModel,
    private val interacted: () -> Unit,
) {
    /** The temporary speed while the screen is held, or null when it is not. */
    var speed by mutableStateOf<Float?>(null)
        private set

    private var speedBeforeHold = 1f
    private var wasPausedBeforeHold = false

    /** Whether holding may start for a finger that went down at [downX] on a picture [width] pixels wide. */
    fun canStart(downX: Float, width: Float): Boolean = downX >= width * HOLD_ZONE_START

    fun onStarted() {
        interacted()
        speedBeforeHold = model.playbackSpeed
        wasPausedBeforeHold = !model.isPlaying
        if (wasPausedBeforeHold) model.play()
        apply(HOLD_BASE_SPEED)
    }

    /** [rightFraction] is how far the finger moved right from where it started, as a share of the screen width. */
    fun onDragged(rightFraction: Float) {
        if (speed == null) return
        val progress = (rightFraction / HOLD_DRAG_RANGE).coerceIn(0f, 1f)
        val newSpeed = HOLD_BASE_SPEED + progress * (HOLD_MAX_SPEED - HOLD_BASE_SPEED)
        // Count whole steps and divide once, so the value is the float nearest to e.g. 2.3.
        val tenths = (newSpeed * HOLD_STEPS_PER_UNIT).roundToInt()
        apply(tenths / HOLD_STEPS_PER_UNIT)
    }

    fun onEnded() {
        if (speed == null) return
        interacted()
        speed = null
        model.changePlaybackSpeed(speedBeforeHold)
        if (wasPausedBeforeHold) {
            model.pause()
            // Drops audio buffered at the hold speed. Not 0: the player ignores a seek to where it already is.
            model.skipBy(-1)
        }
    }

    /** Gives the speed back without any other effect, for when the video closes in the middle of a hold. */
    internal fun cancel() {
        // The speed outlives the video in the player, so a hold in progress must give it back.
        if (speed != null) model.changePlaybackSpeed(speedBeforeHold)
        speed = null
    }

    private fun apply(newSpeed: Float) {
        if (newSpeed == speed) return
        speed = newSpeed
        model.changePlaybackSpeed(newSpeed)
    }
}
