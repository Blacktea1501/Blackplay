package dev.blacktea.videoplayer.controller

import android.net.Uri
import dev.blacktea.videoplayer.model.*

/** A [PlayerModel] with no player behind it: plain fields the tests set, and a log of what the controller asked for. */
class FakePlayerModel : PlayerModel {
    override var hasVideo = true
    override val videoUri: Uri? = null
    override var videoId: Long? = null
    override var isPlaying = true
    override var positionMs = 0L
    override var durationMs = 100_000L
    override var playbackSpeed = 1f
    override var isLooping = false
    override var hasEnded = false
    override var playbackError: PlaybackError? = null
    override val videoInfo: VideoInfo? = null
    override var videoAspectRatio: Float? = 16f / 9f
    override var skipSeconds = 10
    override var autoHideControls = true
    override var autoHideSeconds = 5
    override var fadeControls = true
    override var storagePermissionAsked = false
    override var audioTracks: List<TrackOption> = emptyList()
    override var subtitleTracks: List<TrackOption> = emptyList()

    var plays = 0
    var pauses = 0
    var loopToggles = 0
    val seeks = mutableListOf<Long>()
    val skips = mutableListOf<Long>()
    val steps = mutableListOf<Boolean>()
    var progressRefreshes = 0
    var closes = 0
    val scrubbingModeChanges = mutableListOf<Boolean>()
    var lastScrubWasExact = false
    val openedUris = mutableListOf<Uri>()
    val openedVideoIds = mutableListOf<Long>()
    val selectedAudioIds = mutableListOf<String>()
    val selectedSubtitleIds = mutableListOf<String?>()
    val addedSubtitleFiles = mutableListOf<Uri>()

    /** What [addSubtitleFile] answers: false plays a file the player cannot read. */
    var acceptsSubtitleFiles = true

    override fun open(uri: Uri) {
        openedUris += uri
    }

    override fun open(video: VideoItem) {
        openedVideoIds += video.id
        videoId = video.id
    }

    override fun close() {
        closes++
        hasVideo = false
        isPlaying = false
    }

    override fun markStoragePermissionAsked() {
        storagePermissionAsked = true
    }

    override fun play() {
        plays++
        isPlaying = true
    }

    override fun pause() {
        pauses++
        isPlaying = false
    }

    override fun seekTo(positionMs: Long) {
        seeks += positionMs
    }

    override fun skipBy(deltaMs: Long) {
        skips += deltaMs
    }

    override fun changePlaybackSpeed(speed: Float) {
        playbackSpeed = speed
    }

    override fun toggleLoop() {
        loopToggles++
        isLooping = !isLooping
    }

    override fun stepFrame(forward: Boolean) {
        steps += forward
    }

    override fun selectAudioTrack(id: String) {
        selectedAudioIds += id
    }

    override fun selectSubtitleTrack(id: String?) {
        selectedSubtitleIds += id
    }

    override fun addSubtitleFile(uri: Uri): Boolean {
        if (acceptsSubtitleFiles) addedSubtitleFiles += uri
        return acceptsSubtitleFiles
    }

    override fun changeSkipSeconds(seconds: Int) {
        skipSeconds = seconds
    }

    override fun changeAutoHideControls(enabled: Boolean) {
        autoHideControls = enabled
    }

    override fun changeAutoHideSeconds(seconds: Int) {
        autoHideSeconds = seconds
    }

    override fun changeFadeControls(enabled: Boolean) {
        fadeControls = enabled
    }

    override fun changeScrubbingMode(enabled: Boolean, exact: Boolean) {
        scrubbingModeChanges += enabled
        if (enabled) lastScrubWasExact = exact
    }

    override fun refreshProgress() {
        progressRefreshes++
    }

    override fun refreshVideoInfo() = Unit
}
