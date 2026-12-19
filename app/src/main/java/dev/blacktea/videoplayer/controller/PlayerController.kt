package dev.blacktea.videoplayer.controller

import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.*
import dev.blacktea.videoplayer.model.PlayerModel
import dev.blacktea.videoplayer.model.VideoItem
import kotlinx.coroutines.*
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds

private val PROGRESS_POLL = 100.milliseconds

/** A second press of Previous within this time goes to the video before, instead of restarting again. */
private val PREVIOUS_DOUBLE_PRESS = 400.milliseconds

// Zoom: 1 is the whole video in view. Double-tapping zooms until the picture fills the view.
private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 8f

// Hold-to-fast-forward: starts at the base speed; dragging right raises it, in 0.1 steps, to the max.
private const val HOLD_BASE_SPEED = 2f
private const val HOLD_MAX_SPEED = 4f
private const val HOLD_STEPS_PER_UNIT = 10f // steps of 0.1

/**
 * Double tap zones, as a share of the screen width: a double tap in the left part skips back, one in the
 * right part skips forward, and one in between zooms. The right part is also where a hold starts, but a hold
 * needs a long press, so the two never meet.
 */
private const val SKIP_ZONE = 1f / 3f

/** A tap in a skip zone waits this long for a second tap before it shows or hides the controls. A little longer than the view's double tap window. */
private val DOUBLE_TAP_WAIT = 350.milliseconds

/** Holding starts only in the right part of the screen, from this share of the width on. */
private const val HOLD_ZONE_START = 0.5f

/** A swipe that starts this close to the left or right edge never seeks, so the system back gesture still works. */
private const val SWIPE_EDGE_DEADZONE_DP = 40f

/** Two taps count as a double tap when they come this close together in time and place. */
private const val DOUBLE_TAP_WINDOW_MS = 300L
private const val DOUBLE_TAP_MAX_DISTANCE_PX = 100f

/** How long the "skipped" label stays on screen. */
private val SKIP_FLASH_TIME = 700.milliseconds

/**
 * Swiping across the picture seeks by a fixed time per screen width, however long the video is.
 * That keeps it precise on long videos, where the seek bar jumps over many frames per pixel.
 */
private const val SWIPE_SEEK_MS_PER_SCREEN = 60_000L

/** Dragging right this share of the screen width goes from the base speed to the max speed. */
private const val HOLD_DRAG_RANGE = 0.3f

// Floating window: Android only accepts shapes between about 1:2.39 and 2.39:1.
private const val DEFAULT_PIP_ASPECT = 16f / 9f
private const val MIN_PIP_ASPECT = 1f / 2.39f
private const val MAX_PIP_ASPECT = 2.39f

/** A skip made by a double tap on the picture: its direction and length, for the label that shows it. */
class SkipFlash(val forward: Boolean, val seconds: Int)

/** What a finger that went down on the picture is doing, judged by how far it has moved: see [PlayerController.swipeVerdict]. */
enum class SwipeVerdict {
    /** It has not moved far enough to tell. */
    Undecided,

    /** It moves sideways: a seek. */
    Seek,

    /** It moves up or down: not a seek. */
    Reject,
}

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
    /** The videos Next and Previous move through: the open video's folder in the library, in its order. */
    private val playlist: () -> List<VideoItem> = { emptyList() },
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

    /** True after the Share button, until the view has opened the share sheet and called [onShareLaunched]. */
    var shareRequested by mutableStateOf(false)
        private set

    /** The link of the open video to hand to the share sheet while a share is requested, otherwise null. */
    val shareUri: Uri?
        get() = if (shareRequested && model.hasVideo) model.videoUri else null

    /** How far the video is zoomed in. 1 is the normal, whole picture. */
    var zoom by mutableFloatStateOf(MIN_ZOOM)
        private set

    /** How far the zoomed picture is moved from the center, in pixels. */
    var panX by mutableFloatStateOf(0f)
        private set
    var panY by mutableFloatStateOf(0f)
        private set

    /** True while the app shows as a small floating window over other apps. The view hides all controls then. */
    var pictureInPictureActive by mutableStateOf(false)
        private set

    /** The temporary speed while the screen is held, or null when it is not. */
    var holdSpeed by mutableStateOf<Float?>(null)
        private set

    /** The skip a double tap just made, shown as a label for a moment, or null. */
    var skipFlash by mutableStateOf<SkipFlash?>(null)
        private set

    /** While a swipe on the picture seeks: how far it has moved the position, in milliseconds (negative is back). Otherwise null. */
    var swipeSeekDeltaMs by mutableStateOf<Long?>(null)
        private set

    private var swipeSeekStartMs = 0L

    /** When and where the latest tap on the picture began, so the next one can be told as a double tap. Null when none counts. */
    private var lastTapUpMs: Long? = null
    private var lastTapDownX = 0f
    private var lastTapDownY = 0f

    private var skipFlashJob: Job? = null

    /** A tap in a skip zone that waits to see whether a second tap follows. */
    private var pendingTap: Job? = null

    /** Whether the controls were shown before the latest tap on the picture, so a double tap can undo what its first tap did. */
    private var controlsBeforeTap: Boolean? = null
    private var wasPlayingBeforeScrub = false
    private var uriWaitingForPermission: Uri? = null
    private var speedBeforeHold = 1f
    private var wasPausedBeforeHold = false
    private var wasPlayingBeforeLibrary = false
    private var lastInteractionMs = clock()
    private var lastPreviousPressMs: Long? = null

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

    /**
     * Whether leaving the app should shrink it to a floating window: only while a video is playing
     * on screen, not in the library or on the settings page, and not while the user is dragging the seek bar.
     */
    val canEnterPictureInPicture: Boolean
        get() = model.hasVideo && model.isPlaying && !libraryVisible && !settingsVisible && !scrubbing

    /** Width divided by height for the floating window: the video's own shape, kept within what Android allows. */
    val pictureInPictureAspectRatio: Float
        get() = (model.videoAspectRatio ?: DEFAULT_PIP_ASPECT).coerceIn(MIN_PIP_ASPECT, MAX_PIP_ASPECT)

    /** What the floating window's button shows: pause while the video plays, play otherwise. */
    val pictureInPictureShowsPause: Boolean
        get() = model.isPlaying

    /** The position the seek bar should show: the drag position while dragging. */
    val displayedPositionMs: Long
        get() = if (scrubbing) (scrubFraction * model.durationMs).toLong() else model.positionMs

    /** Whether there is a video after the open one in the playlist. Previous always works: it can restart the video. */
    val hasNextVideo: Boolean
        get() = videoNextTo(+1) != null

    init {
        // Keeps the model's position current, but only while someone can see it.
        scope.launch {
            while (isActive) {
                if (controlsVisible && model.hasVideo) model.refreshProgress()
                if (controlsVisible && isIdle()) controlsVisible = false
                if (settingsVisible && model.hasVideo) model.refreshVideoInfo()
                delay(PROGRESS_POLL)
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

    /** The share button: the video pauses, and the open video is offered to other apps. */
    fun onShareClicked() {
        if (!model.hasVideo) return
        interacted()
        // Pausing also keeps the floating window from opening when the share sheet takes over the screen.
        if (model.isPlaying) model.togglePlayPause()
        shareRequested = true
    }

    /** The view has opened the share sheet. */
    fun onShareLaunched() {
        shareRequested = false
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

    /** Videos went to the trash. If the open one is among them, it closes and the library shows. */
    fun onVideosRemoved(ids: Set<Long>) {
        val open = model.videoId ?: return
        if (open in ids) onBackPressed()
    }

    /** Back while a video is on screen: the video closes and the library shows. */
    fun onBackPressed() {
        if (!model.hasVideo) return
        // The speed outlives the video in the player, so a hold in progress must give it back.
        if (holdSpeed != null) model.changePlaybackSpeed(speedBeforeHold)
        holdSpeed = null
        speedMenuVisible = false
        scrubbing = false
        swipeSeekDeltaMs = null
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
        prepareForNewVideo()
        model.open(uri)
    }

    private fun startVideo(video: VideoItem) {
        prepareForNewVideo()
        model.open(video)
    }

    private fun prepareForNewVideo() {
        wasPlayingBeforeLibrary = false
        libraryRequested = false
        resetZoom()
    }

    /** The video [offset] places from the open one in the playlist, or null past its ends or when the open video is not in it. */
    private fun videoNextTo(offset: Int): VideoItem? {
        val id = model.videoId ?: return null
        val videos = playlist()
        val index = videos.indexOfFirst { it.id == id }
        if (index < 0) return null
        return videos.getOrNull(index + offset)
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

    /** The app became a floating window, or grew back to full size. The window is too small for controls, so they hide. */
    fun onPictureInPictureModeChanged(active: Boolean) {
        if (active == pictureInPictureActive) return
        pictureInPictureActive = active
        if (active) {
            speedMenuVisible = false
            controlsVisible = false
            resetZoom()
        } else {
            controlsVisible = true
            interacted()
        }
    }

    /** The button in the floating window was pressed. */
    fun onPictureInPictureButtonClicked() {
        model.togglePlayPause()
    }

    /** The user closed the floating window: the video must not play on in the background. */
    fun onPictureInPictureDismissed() {
        pictureInPictureActive = false
        controlsVisible = true
        if (model.isPlaying) model.togglePlayPause()
    }

    /**
     * A tap at [x] on the picture, which is [width] pixels wide. It shows or hides the controls. In the skip zones the
     * tap waits a moment first, because it may be the start of a double tap, which skips and must not touch the controls.
     */
    fun onSurfaceTapped(x: Float = 0.5f, width: Float = 1f) {
        interacted()
        if (!inSkipZone(x, width)) {
            controlsBeforeTap = controlsVisible
            controlsVisible = !controlsVisible
            return
        }
        controlsBeforeTap = null
        // An older tap that still waits is not part of this pair: it goes first.
        pendingTap?.let { it.cancel(); controlsVisible = !controlsVisible }
        pendingTap = scope.launch {
            delay(DOUBLE_TAP_WAIT)
            pendingTap = null
            controlsVisible = !controlsVisible
        }
    }

    /**
     * A finger went down at ([downX], [downY]) and came up at [upX] at [upTimeMs]; the picture is [width] by [height] pixels.
     * A second tap close to the first in time and place is a double tap, otherwise it is a tap.
     * Returns true for a double tap, which the view then does not pass on as a tap to anything else.
     */
    fun onPictureTapped(downX: Float, downY: Float, upX: Float, upTimeMs: Long, width: Float, height: Float): Boolean {
        val lastUp = lastTapUpMs
        val isSecondTap = lastUp != null &&
            upTimeMs - lastUp <= DOUBLE_TAP_WINDOW_MS &&
            hypot(downX - lastTapDownX, downY - lastTapDownY) <= DOUBLE_TAP_MAX_DISTANCE_PX
        if (isSecondTap) {
            lastTapUpMs = null
            onDoubleTapped(upX, width, height)
        } else {
            lastTapUpMs = upTimeMs
            lastTapDownX = downX
            lastTapDownY = downY
            onSurfaceTapped(upX, width)
        }
        return isSecondTap
    }

    /** Whether holding may start for a finger that went down at [downX] on a picture [width] pixels wide. */
    fun canStartHold(downX: Float, width: Float): Boolean = downX >= width * HOLD_ZONE_START

    private fun inSkipZone(x: Float, width: Float): Boolean = x < width * SKIP_ZONE || x > width * (1f - SKIP_ZONE)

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

    /**
     * A double tap at [x] on a view [width] by [height] pixels. The left third skips back and the right third
     * skips forward, by the skip time of the settings. The middle zooms, as [onZoomDoubleTapped] says.
     * A double tap is no wish to show or hide the controls. A first tap in a skip zone waits and is dropped here,
     * a first tap in the middle already acted, so the controls go back as they were. The view does not count the second tap as a tap.
     */
    fun onDoubleTapped(x: Float, width: Float, height: Float) {
        pendingTap?.cancel()
        pendingTap = null
        when {
            x < width * SKIP_ZONE -> skipByDoubleTap(forward = false)
            x > width * (1f - SKIP_ZONE) -> skipByDoubleTap(forward = true)
            else -> {
                // The first tap of this pair already showed or hid the controls at once: undo that.
                controlsBeforeTap?.let { controlsVisible = it }
                controlsBeforeTap = null
                onZoomDoubleTapped(width, height)
            }
        }
    }

    private fun skipByDoubleTap(forward: Boolean) {
        onSkipClicked(forward)
        val flash = SkipFlash(forward, model.skipSeconds)
        skipFlash = flash
        skipFlashJob?.cancel()
        skipFlashJob = scope.launch {
            delay(SKIP_FLASH_TIME)
            skipFlash = null
        }
    }

    /** Plays the video after this one in the library list. At the end of the list nothing happens. */
    fun onNextClicked() {
        interacted()
        videoNextTo(+1)?.let(::startVideo)
    }

    /**
     * One press restarts the video. A second press right after goes to the video before it,
     * or restarts again when there is none. The restart is instant, so the double press has no delay to wait out.
     */
    fun onPreviousClicked() {
        interacted()
        val now = clock()
        val lastPress = lastPreviousPressMs
        val previous = videoNextTo(-1)
        if (lastPress != null && (now - lastPress).milliseconds <= PREVIOUS_DOUBLE_PRESS && previous != null) {
            lastPreviousPressMs = null
            startVideo(previous)
        } else {
            lastPreviousPressMs = now
            model.seekTo(0L)
        }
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
        val tenths = (speed * HOLD_STEPS_PER_UNIT).roundToInt()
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

    /**
     * Whether a finger that went down at [downX] on a picture [width] pixels wide may start a swipe seek. Not while zoomed
     * in, where a drag moves the picture, and not at the left and right edge, which belongs to the system back gesture.
     * [density] is the screen's pixels per dp.
     */
    fun canStartSwipeSeek(downX: Float, width: Float, density: Float): Boolean {
        val edge = SWIPE_EDGE_DEADZONE_DP * density
        return zoom <= MIN_ZOOM && downX >= edge && downX <= width - edge
    }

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
        beginScrub(exact = true)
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
    fun onScrubStarted() = beginScrub(exact = false)

    private fun beginScrub(exact: Boolean) {
        interacted()
        scrubbing = true
        wasPlayingBeforeScrub = model.isPlaying
        if (wasPlayingBeforeScrub) model.togglePlayPause()
        // Scrubbing mode makes seeks quick enough to keep up with a drag.
        model.changeScrubbingMode(true, exact)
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
