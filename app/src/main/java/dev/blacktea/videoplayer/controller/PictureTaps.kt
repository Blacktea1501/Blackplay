package dev.blacktea.videoplayer.controller

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.blacktea.videoplayer.model.PlayerSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/**
 * Double tap zones, as a share of the screen width: a double tap in the left part skips back, one in the
 * right part skips forward, and one in between zooms. The right part is also where a hold starts, but a hold
 * needs a long press, so the two never meet.
 */
private const val SKIP_ZONE = 1f / 3f

/**
 * A tap in a skip zone waits for a second tap before it shows or hides the controls: as long as a double tap may
 * take, and this much more, so a second tap right at the limit still finds it waiting.
 */
private val DOUBLE_TAP_WAIT_MARGIN = 50.milliseconds

/** How long the "skipped" label stays on screen. */
private val SKIP_FLASH_TIME = 700.milliseconds

/** A skip made by a double tap on the picture: its direction and length, for the label that shows it. */
class SkipFlash(val forward: Boolean, val seconds: Int)

/**
 * What a tap or double tap on the picture does: a tap shows or hides the controls, a double tap skips or zooms.
 * Reached as `controller.taps`. The state it changes belongs to the controller, so it works through
 * [controlsVisible], [skip] and [zoomToggle].
 */
class PictureTaps internal constructor(
    private val settings: PlayerSettings,
    private val scope: CoroutineScope,
    private val interacted: () -> Unit,
    private val controlsVisible: () -> Boolean,
    private val setControlsVisible: (Boolean) -> Unit,
    private val skip: (forward: Boolean) -> Unit,
    private val zoomToggle: (width: Float, height: Float) -> Unit,
) {
    /** The skip a double tap just made, shown as a label for a moment, or null. */
    var skipFlash by mutableStateOf<SkipFlash?>(null)
        private set

    private var skipFlashJob: Job? = null

    /** A tap in a skip zone that waits to see whether a second tap follows. */
    private var pendingTap: Job? = null

    /** Whether the controls were shown before the latest tap on the picture, so a double tap can undo what its first tap did. */
    private var controlsBeforeTap: Boolean? = null

    /** When and where the latest tap on the picture began, so the next one can be told as a double tap. Null when none counts. */
    private var lastTapUpMs: Long? = null
    private var lastTapDownX = 0f
    private var lastTapDownY = 0f

    /**
     * A tap at [x] on the picture, which is [width] pixels wide. It shows or hides the controls. In the skip zones the
     * tap waits for [wait] first, because it may be the start of a double tap, which skips and must not touch the controls.
     */
    private fun onSurfaceTapped(x: Float, width: Float, wait: Duration) {
        interacted()
        if (!inSkipZone(x, width)) {
            controlsBeforeTap = controlsVisible()
            toggleControls()
            return
        }
        controlsBeforeTap = null
        // An older tap that still waits is not part of this pair: it goes first.
        pendingTap?.let { it.cancel(); toggleControls() }
        pendingTap = scope.launch {
            delay(wait)
            pendingTap = null
            toggleControls()
        }
    }

    /**
     * A finger went down at ([downX], [downY]) and came up at [upX] at [upTimeMs]; the picture is [width] by [height] pixels.
     * A second tap that comes up within [doubleTapTimeoutMs] of the first and goes down within [doubleTapSlop] pixels
     * of it is a double tap, otherwise it is a tap. The view passes the system's values for both, so a double tap
     * feels as it does everywhere else on the device.
     * Returns true for a double tap, which the view then does not pass on as a tap to anything else.
     */
    fun onPictureTapped(
        downX: Float,
        downY: Float,
        upX: Float,
        upTimeMs: Long,
        width: Float,
        height: Float,
        doubleTapTimeoutMs: Long,
        doubleTapSlop: Float,
    ): Boolean {
        val timeout = doubleTapTimeoutMs.milliseconds
        val lastUp = lastTapUpMs
        val isSecondTap = lastUp != null &&
            (upTimeMs - lastUp).milliseconds <= timeout &&
            hypot(downX - lastTapDownX, downY - lastTapDownY) <= doubleTapSlop
        if (isSecondTap) {
            lastTapUpMs = null
            onDoubleTapped(upX, width, height)
        } else {
            lastTapUpMs = upTimeMs
            lastTapDownX = downX
            lastTapDownY = downY
            onSurfaceTapped(upX, width, wait = timeout + DOUBLE_TAP_WAIT_MARGIN)
        }
        return isSecondTap
    }

    /**
     * A double tap at [x] on a view [width] by [height] pixels. The left third skips back and the right third
     * skips forward, by the skip time of the settings. The middle zooms.
     * A double tap is no wish to show or hide the controls. A first tap in a skip zone waits and is dropped here,
     * a first tap in the middle already acted, so the controls go back as they were. The view does not count the second tap as a tap.
     */
    private fun onDoubleTapped(x: Float, width: Float, height: Float) {
        pendingTap?.cancel()
        pendingTap = null
        when {
            x < width * SKIP_ZONE -> skipByDoubleTap(forward = false)
            x > width * (1f - SKIP_ZONE) -> skipByDoubleTap(forward = true)
            else -> {
                // The first tap of this pair already showed or hid the controls at once: undo that.
                controlsBeforeTap?.let(setControlsVisible)
                controlsBeforeTap = null
                zoomToggle(width, height)
            }
        }
    }

    private fun toggleControls() = setControlsVisible(!controlsVisible())

    private fun inSkipZone(x: Float, width: Float): Boolean = x < width * SKIP_ZONE || x > width * (1f - SKIP_ZONE)

    private fun skipByDoubleTap(forward: Boolean) {
        skip(forward)
        skipFlash = SkipFlash(forward, settings.skipSeconds)
        skipFlashJob?.cancel()
        skipFlashJob = scope.launch {
            delay(SKIP_FLASH_TIME)
            skipFlash = null
        }
    }
}
