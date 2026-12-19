package dev.blacktea.videoplayer.controller

import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.*
import dev.blacktea.videoplayer.model.PlayerModel
import dev.blacktea.videoplayer.model.VideoItem
import kotlinx.coroutines.*
import kotlin.time.Duration.Companion.milliseconds

private val PROGRESS_POLL = 100.milliseconds

/** A second press of Previous within this time goes to the video before, instead of restarting again. */
private val PREVIOUS_DOUBLE_PRESS = 400.milliseconds

// Floating window: Android only accepts shapes between about 1:2.39 and 2.39:1.
private const val DEFAULT_PIP_ASPECT = 16f / 9f
private const val MIN_PIP_ASPECT = 1f / 2.39f
private const val MAX_PIP_ASPECT = 2.39f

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

    /**
     * True once a video from another app was opened or refused. The view tells the activity to drop the request,
     * so a later start does not open it again, then calls [onExternalRequestDropped].
     */
    var externalRequestFinished by mutableStateOf(false)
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

    // The parts of the interaction that have their own rules. This class holds what they share and passes the calls on.
    private val zoomState = ZoomState(model)
    private val hold = HoldGesture(model, ::interacted)
    private val scrubber = Scrubber(model, isZoomedIn = { zoomState.isZoomedIn }, interacted = ::interacted)
    private val taps = PictureTaps(
        model = model,
        scope = scope,
        interacted = ::interacted,
        controlsVisible = { controlsVisible },
        setControlsVisible = { controlsVisible = it },
        skip = ::onSkipClicked,
        zoomToggle = zoomState::onDoubleTapped,
    )

    /** The audio and subtitle menu: its state, the choices it lists and the file picker for subtitle files. */
    val tracks = TrackChoices(model, ::interacted)

    /** How far the video is zoomed in. 1 is the normal, whole picture. */
    val zoom: Float get() = zoomState.zoom

    /** How far the zoomed picture is moved from the center, in pixels. */
    val panX: Float get() = zoomState.panX
    val panY: Float get() = zoomState.panY

    /** True while the seek bar or a swipe on the picture is being dragged. */
    val scrubbing: Boolean get() = scrubber.scrubbing
    val scrubFraction: Float get() = scrubber.scrubFraction

    /** While a swipe on the picture seeks: how far it has moved the position, in milliseconds (negative is back). Otherwise null. */
    val swipeSeekDeltaMs: Long? get() = scrubber.swipeSeekDeltaMs

    /** True while the app shows as a small floating window over other apps. The view hides all controls then. */
    var pictureInPictureActive by mutableStateOf(false)
        private set

    /** The temporary speed while the screen is held, or null when it is not. */
    val holdSpeed: Float? get() = hold.speed

    /** The skip a double tap just made, shown as a label for a moment, or null. */
    val skipFlash: SkipFlash? get() = taps.skipFlash

    private var uriWaitingForPermission: Uri? = null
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
        get() = scrubber.displayedPositionMs

    /** Whether there is a video after the open one in the playlist. Previous always works: it can restart the video. */
    val hasNextVideo: Boolean
        get() = videoNextTo(+1) != null

    /** The loop that keeps the position current and hides idle controls. It runs only while the app can be seen. */
    private var pollJob: Job? = null

    init {
        // The controller is made as the app comes up, so it starts out visible.
        onAppVisible()
    }

    /** The app can be seen again, on screen or as a floating window: the position and the auto-hide countdown are checked again. */
    fun onAppVisible() {
        if (pollJob?.isActive == true) return
        pollJob = scope.launch {
            while (isActive) {
                if (controlsVisible && model.hasVideo) model.refreshProgress()
                if (controlsVisible && isIdle()) controlsVisible = false
                if (settingsVisible && model.hasVideo) model.refreshVideoInfo()
                delay(PROGRESS_POLL)
            }
        }
    }

    /** The app is out of sight: nothing on screen needs updating, so the checks stop until [onAppVisible]. */
    fun onAppHidden() {
        pollJob?.cancel()
        pollJob = null
    }

    /** Restarts the auto-hide countdown. Every user action calls this. */
    private fun interacted() {
        lastInteractionMs = clock()
    }

    /** True once the user has left the controls alone long enough, and nothing is holding them open. */
    private fun isIdle(): Boolean {
        if (!model.autoHideControls) return false
        // A video that cannot play keeps the controls, so the way back to the library stays in sight.
        val busy = scrubbing || speedMenuVisible || tracks.menuVisible || settingsVisible || holdSpeed != null || model.playbackError != null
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
        model.pause()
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
        model.pause()
        libraryRequested = true
    }

    /** Back from the library, or the same video chosen again: the library closes and the old video carries on if it was playing. */
    fun onLibraryClosed() {
        libraryRequested = false
        if (wasPlayingBeforeLibrary && model.hasVideo) model.play()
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
        hold.cancel()
        speedMenuVisible = false
        tracks.close()
        scrubber.cancel()
        wasPlayingBeforeLibrary = false
        libraryRequested = false
        controlsVisible = true
        zoomState.reset()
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
        zoomState.reset()
    }

    /** The video [offset] places from the open one in the playlist, or null past its ends or when the open video is not in it. */
    private fun videoNextTo(offset: Int): VideoItem? {
        val id = model.videoId ?: return null
        val videos = playlist()
        val index = videos.indexOfFirst { it.id == id }
        if (index < 0) return null
        return videos.getOrNull(index + offset)
    }

    /**
     * A video chosen in the system file picker. The video that is open already only closes the library, so it carries on
     * where it was, unless it failed to play: then it opens again, as a retry.
     */
    fun onVideoPicked(uri: Uri) {
        interacted()
        if (uri == model.videoUri && model.playbackError == null) onLibraryClosed() else startVideo(uri)
    }

    /** A video tapped in the library. Like [onVideoPicked], the open video only closes the library, unless it failed to play. */
    fun onLibraryVideoChosen(video: VideoItem) {
        interacted()
        if (video.id == model.videoId && model.playbackError == null) onLibraryClosed() else startVideo(video)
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
            externalRequestFinished = true
        }
    }

    fun onPermissionResult(granted: Boolean) {
        permissionRequested = false
        val uri = uriWaitingForPermission ?: return
        uriWaitingForPermission = null
        if (granted) {
            startVideo(uri)
        } else {
            // Only a refused request for a video is worth a message. The library shows its own hint.
            permissionDenied = true
        }
        // Either way the request is over, so a later request for the same video is a new one.
        externalRequestFinished = true
    }

    fun onPermissionMessageShown() {
        permissionDenied = false
    }

    /** The view has told the activity that the request from the other app is finished. */
    fun onExternalRequestDropped() {
        externalRequestFinished = false
    }

    /** The app became a floating window, or grew back to full size. The window is too small for controls, so they hide. */
    fun onPictureInPictureModeChanged(active: Boolean) {
        if (active == pictureInPictureActive) return
        pictureInPictureActive = active
        if (active) {
            speedMenuVisible = false
            tracks.close()
            controlsVisible = false
            zoomState.reset()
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
        model.pause()
    }

    /**
     * A tap at [x] on the picture, which is [width] pixels wide. It shows or hides the controls. In the skip zones the
     * tap waits a moment first, because it may be the start of a double tap.
     */
    fun onSurfaceTapped(x: Float = 0.5f, width: Float = 1f) = taps.onSurfaceTapped(x, width)

    /** A tap that came up at [upX]: the controller tells a tap from a double tap. Returns true for a double tap. See [PictureTaps.onPictureTapped]. */
    fun onPictureTapped(downX: Float, downY: Float, upX: Float, upTimeMs: Long, width: Float, height: Float): Boolean =
        taps.onPictureTapped(downX, downY, upX, upTimeMs, width, height)

    /** A double tap at [x]: it skips in the outer thirds and zooms in the middle. See [PictureTaps.onDoubleTapped]. */
    fun onDoubleTapped(x: Float, width: Float, height: Float) = taps.onDoubleTapped(x, width, height)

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

    // Holding the screen for a temporary speed.
    fun canStartHold(downX: Float, width: Float): Boolean = hold.canStart(downX, width)
    fun onHoldStarted() = hold.onStarted()
    fun onHoldDragged(rightFraction: Float) = hold.onDragged(rightFraction)
    fun onHoldEnded() = hold.onEnded()

    // Pinching, dragging and double tapping the picture.
    fun onZoomGesture(
        centroidX: Float,
        centroidY: Float,
        panChangeX: Float,
        panChangeY: Float,
        zoomChange: Float,
        width: Float,
        height: Float,
    ) = zoomState.onGesture(centroidX, centroidY, panChangeX, panChangeY, zoomChange, width, height)

    // Swiping across the picture and dragging the seek bar.
    fun canStartSwipeSeek(downX: Float, width: Float, leftGestureInset: Float, rightGestureInset: Float): Boolean =
        scrubber.canStartSwipeSeek(downX, width, leftGestureInset, rightGestureInset)

    fun swipeVerdict(totalX: Float, totalY: Float, touchSlop: Float): SwipeVerdict =
        scrubber.swipeVerdict(totalX, totalY, touchSlop)

    fun onSwipeSeekStarted() = scrubber.onSwipeSeekStarted()
    fun onSwipeSeekDragged(rightFraction: Float) = scrubber.onSwipeSeekDragged(rightFraction)
    fun onSwipeSeekEnded() = scrubber.onSwipeSeekEnded()
    fun onScrubStarted() = scrubber.onScrubStarted()
    fun onScrubChanged(fraction: Float) = scrubber.onScrubChanged(fraction)
    fun onScrubFinished() = scrubber.onScrubFinished()
}
