package dev.blacktea.videoplayer.controller

import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.blacktea.videoplayer.model.PlayerModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val PROGRESS_POLL_MS = 100L

// Zoom: 1 is the whole video in view. Double-tapping zooms until the picture fills the view.
private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 8f

// Hold-to-fast-forward: starts at the base speed; dragging right raises it, in 0.1 steps, to the max.
private const val HOLD_BASE_SPEED = 2f
private const val HOLD_MAX_SPEED = 4f
private const val HOLD_STEPS_PER_UNIT = 10f // steps of 0.1

/** Dragging right this share of the screen width goes from the base speed to the max speed. */
private const val HOLD_DRAG_RANGE = 0.3f

/**
 * The controller: turns user actions from the view into changes on the [PlayerModel].
 *
 * It also holds the state of the interaction itself (controls shown, seek bar being dragged),
 * which belongs to neither the video nor the drawing code.
 * The view calls the `on...` functions and only reads the state.
 */
class PlayerController(
    private val model: PlayerModel,
    private val scope: CoroutineScope,
    /** The time in milliseconds, for the auto-hide countdown. Tests pass their own. */
    private val clock: () -> Long = SystemClock::elapsedRealtime,
) {
    var controlsVisible by mutableStateOf(true)
        private set
    var scrubbing by mutableStateOf(false)
        private set
    var scrubFraction by mutableFloatStateOf(0f)
        private set
    var speedMenuVisible by mutableStateOf(false)
        private set
    /** True while the settings page (settings and video information) is open. */
    var settingsVisible by mutableStateOf(false)
        private set

    /** True while a video waits for the storage permission. The view shows the system dialog. */
    var permissionRequested by mutableStateOf(false)
        private set

    /** True when the permission was refused. The view shows a message, then calls [onPermissionMessageShown]. */
    var permissionDenied by mutableStateOf(false)
        private set

    /** True while the system file picker should be shown. The view opens it, then calls [onPickerLaunched]. */
    var pickerRequested by mutableStateOf(false)
        private set

    /** True while the user asked for the library with a video open. With no video open the library shows anyway. */
    var libraryRequested by mutableStateOf(false)
        private set

    /** How far the video is zoomed in. 1 is the normal, whole picture. */
    var zoom by mutableFloatStateOf(MIN_ZOOM)
        private set

    /** How far the zoomed picture is moved from the center, in pixels. */
    var panX by mutableFloatStateOf(0f)
        private set
    var panY by mutableFloatStateOf(0f)
        private set

    /** The temporary speed while the screen is held, or null when it is not. */
    var holdSpeed by mutableStateOf<Float?>(null)
        private set

    private var wasPlayingBeforeScrub = false
    private var uriWaitingForPermission: Uri? = null
    private var speedBeforeHold = 1f
    private var wasPausedBeforeHold = false
    private var wasPlayingBeforeLibrary = false
    private var lastInteractionMs = clock()

    /** Whether the library is on screen: the home screen when no video is open, or on request over a video. */
    val libraryVisible: Boolean
        get() = libraryRequested || !model.hasVideo

    /**
     * Whether the status bar (clock, battery) and navigation bar should be hidden: while a video
     * is playing on screen, but not on the settings page or in the library. A swipe from the
     * screen edge shows them for a moment.
     */
    val systemBarsHidden: Boolean
        get() = model.hasVideo && !settingsVisible && !libraryVisible

    /** Whether the screen should stay on: while a video is on screen, so no screen saver or timeout interrupts it. */
    val keepScreenOn: Boolean
        get() = model.hasVideo && !libraryVisible

    /** The position the seek bar should show: the drag position while dragging. */
    val displayedPositionMs: Long
        get() = if (scrubbing) (scrubFraction * model.durationMs).toLong() else model.positionMs

    init {
        // Keeps the model's position current, but only while someone can see it.
        scope.launch {
            while (isActive) {
                if (controlsVisible && model.hasVideo) model.refreshProgress()
                if (controlsVisible && isIdle()) controlsVisible = false
                if (settingsVisible && model.hasVideo) model.refreshVideoInfo()
                delay(PROGRESS_POLL_MS)
            }
        }
    }

    /** Restarts the auto-hide countdown. Every user action calls this. */
    private fun interacted() {
        lastInteractionMs = clock()
    }

    /** True once the user has left the controls alone long enough, and nothing is holding them open. */
    private fun isIdle(): Boolean {
        if (!model.autoHideControls) return false
        val busy = scrubbing || speedMenuVisible || settingsVisible || holdSpeed != null
        return !busy && clock() - lastInteractionMs >= model.autoHideSeconds * 1000L
    }

    /** The app opened. Asks for the video permission once, so file paths from other apps can be read too. */
    fun onAppStarted(hasStoragePermission: Boolean) {
        if (hasStoragePermission || model.storagePermissionAsked) return
        model.markStoragePermissionAsked()
        permissionRequested = true
    }

    /** The library button: the video pauses while the user looks for another one. */
    fun onLibraryClicked() {
        interacted()
        wasPlayingBeforeLibrary = model.hasVideo && model.isPlaying
        if (wasPlayingBeforeLibrary) model.togglePlayPause()
        libraryRequested = true
    }

    /** Back from the library, or the same video chosen again: the library closes and the old video carries on if it was playing. */
    fun onLibraryClosed() {
        libraryRequested = false
        if (wasPlayingBeforeLibrary && model.hasVideo && !model.isPlaying) model.togglePlayPause()
        wasPlayingBeforeLibrary = false
    }

    /** The library's "browse files" button: the system file picker opens, for videos the library does not list. */
    fun onBrowseFilesClicked() {
        pickerRequested = true
    }

    fun onPickerLaunched() {
        pickerRequested = false
    }

    /** The library's "allow access" button. */
    fun onAllowAccessClicked() {
        permissionRequested = true
    }

    /** Back while a video is on screen: the video closes and the library shows. */
    fun onBackPressed() {
        if (!model.hasVideo) return
        // The speed outlives the video in the player, so a hold in progress must give it back.
        if (holdSpeed != null) model.changePlaybackSpeed(speedBeforeHold)
        holdSpeed = null
        speedMenuVisible = false
        scrubbing = false
        wasPlayingBeforeScrub = false
        model.changeScrubbingMode(false)
        wasPlayingBeforeLibrary = false
        libraryRequested = false
        controlsVisible = true
        resetZoom()
        model.close()
    }

    /** Opens [uri] and brings the player to the front. */
    private fun startVideo(uri: Uri) {
        wasPlayingBeforeLibrary = false
        libraryRequested = false
        resetZoom()
        model.open(uri)
    }

    fun onVideoPicked(uri: Uri) {
        interacted()
        startVideo(uri)
    }

    /**
     * A video opened from another app. A plain file path can only be read with the storage
     * permission, so those wait for it; content links already come with access.
     */
    fun onExternalVideoReceived(uri: Uri, hasStoragePermission: Boolean) {
        if (uri.scheme == "file" && !hasStoragePermission) {
            uriWaitingForPermission = uri
            permissionRequested = true
        } else {
            startVideo(uri)
        }
    }

    fun onPermissionResult(granted: Boolean) {
        permissionRequested = false
        val uri = uriWaitingForPermission
        uriWaitingForPermission = null
        if (granted && uri != null) {
            startVideo(uri)
        } else if (uri != null) {
            // Only a refused request for a video is worth a message. The library shows its own hint.
            permissionDenied = true
        }
    }

    fun onPermissionMessageShown() {
        permissionDenied = false
    }

    fun onSurfaceTapped() {
        interacted()
        controlsVisible = !controlsVisible
    }

    fun onPlayPauseClicked() {
        interacted()
        model.togglePlayPause()
    }

    fun onLoopClicked() {
        interacted()
        model.toggleLoop()
    }

    fun onStepClicked(forward: Boolean) {
        interacted()
        model.stepFrame(forward)
    }

    fun onSkipClicked(forward: Boolean) {
        interacted()
        val deltaMs = model.skipSeconds * 1000L
        model.skipBy(if (forward) deltaMs else -deltaMs)
    }

    fun onSettingsButtonClicked() {
        interacted()
        settingsVisible = true
    }

    fun onSettingsClosed() {
        interacted()
        settingsVisible = false
    }

    fun onSkipSecondsSelected(seconds: Int) = model.changeSkipSeconds(seconds)

    fun onFadeToggled(enabled: Boolean) {
        model.changeFadeControls(enabled)
        interacted()
    }

    fun onAutoHideSecondsSelected(seconds: Int) {
        model.changeAutoHideSeconds(seconds)
        interacted()
    }

    fun onAutoHideToggled(enabled: Boolean) {
        model.changeAutoHideControls(enabled)
        interacted()
    }

    fun onSpeedButtonClicked() {
        interacted()
        speedMenuVisible = !speedMenuVisible
    }

    fun onSpeedMenuDismissed() {
        interacted()
        speedMenuVisible = false
    }

    fun onSpeedSelected(speed: Float) {
        interacted()
        model.changePlaybackSpeed(speed)
        speedMenuVisible = false
    }

    fun onHoldStarted() {
        interacted()
        speedBeforeHold = model.playbackSpeed
        wasPausedBeforeHold = !model.isPlaying
        if (wasPausedBeforeHold) model.togglePlayPause()
        applyHoldSpeed(HOLD_BASE_SPEED)
    }

    /** [rightFraction] is how far the finger moved right from where it started, as a share of the screen width. */
    fun onHoldDragged(rightFraction: Float) {
        if (holdSpeed == null) return
        val progress = (rightFraction / HOLD_DRAG_RANGE).coerceIn(0f, 1f)
        val speed = HOLD_BASE_SPEED + progress * (HOLD_MAX_SPEED - HOLD_BASE_SPEED)
        // Count whole steps and divide once, so the value is the float nearest to e.g. 2.3.
        val tenths = Math.round(speed * HOLD_STEPS_PER_UNIT)
        applyHoldSpeed(tenths / HOLD_STEPS_PER_UNIT)
    }

    fun onHoldEnded() {
        if (holdSpeed == null) return
        interacted()
        holdSpeed = null
        model.changePlaybackSpeed(speedBeforeHold)
        if (wasPausedBeforeHold && model.isPlaying) model.togglePlayPause()
    }

    private fun applyHoldSpeed(speed: Float) {
        if (speed == holdSpeed) return
        holdSpeed = speed
        model.changePlaybackSpeed(speed)
    }

    /**
     * A pinch or drag on the picture. The point under the fingers stays under the fingers.
     * Positions are in pixels, relative to the top left of the view, which is [width] by [height].
     */
    fun onZoomGesture(
        centroidX: Float,
        centroidY: Float,
        panChangeX: Float,
        panChangeY: Float,
        zoomChange: Float,
        width: Float,
        height: Float,
    ) {
        applyZoom(zoom * zoomChange, centroidX, centroidY, panChangeX, panChangeY, width, height)
    }

    /**
     * Double tap: the picture grows, centered, until it fills the whole view (the parts that
     * stick out are cut off). Another double tap returns to the normal, whole picture.
     */
    fun onZoomDoubleTapped(width: Float, height: Float) {
        if (zoom > MIN_ZOOM) {
            resetZoom()
            return
        }
        val videoAspect = model.videoAspectRatio ?: return
        val viewAspect = width / height
        // Whichever way the picture is letterboxed, this scales its short side up to the view.
        val fillZoom = maxOf(videoAspect / viewAspect, viewAspect / videoAspect)
        applyZoom(fillZoom, width / 2, height / 2, 0f, 0f, width, height)
    }

    private fun resetZoom() {
        zoom = MIN_ZOOM
        panX = 0f
        panY = 0f
    }

    private fun applyZoom(
        requestedZoom: Float,
        centroidX: Float,
        centroidY: Float,
        panChangeX: Float,
        panChangeY: Float,
        width: Float,
        height: Float,
    ) {
        val newZoom = requestedZoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val ratio = newZoom / zoom
        // Offsets are measured from the center of the view, and the zoom also scales around it.
        val fromCenterX = centroidX - width / 2
        val fromCenterY = centroidY - height / 2
        // The picture may be moved only as far as its edges reach the edges of the view.
        val limitX = (newZoom - 1f) * width / 2
        val limitY = (newZoom - 1f) * height / 2
        panX = (fromCenterX - ratio * (fromCenterX - panX) + panChangeX).coerceIn(-limitX, limitX)
        panY = (fromCenterY - ratio * (fromCenterY - panY) + panChangeY).coerceIn(-limitY, limitY)
        zoom = newZoom
    }

    /** The video pauses while the bar is dragged, and the picture follows the finger. */
    fun onScrubStarted() {
        interacted()
        scrubbing = true
        wasPlayingBeforeScrub = model.isPlaying
        if (wasPlayingBeforeScrub) model.togglePlayPause()
        // Scrubbing mode makes seeks quick enough to keep up with a drag.
        model.changeScrubbingMode(true)
    }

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
        if (wasPlayingBeforeScrub && !model.isPlaying && !model.hasEnded) model.togglePlayPause()
        wasPlayingBeforeScrub = false
    }
}
