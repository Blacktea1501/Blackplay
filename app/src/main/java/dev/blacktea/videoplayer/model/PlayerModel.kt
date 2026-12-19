package dev.blacktea.videoplayer.model

import android.net.Uri

/**
 * The model: what is playing, and the playback operations on it.
 *
 * The state is observable, so views redraw when it changes. The controller works only against
 * this interface, which lets tests replace the real player with a fake. Call from the main thread.
 */
interface PlayerModel {
    /** The open video, or null when none is open. */
    val videoUri: Uri?

    /** True while a video is open. */
    val hasVideo: Boolean get() = videoUri != null

    /** The library id of the open video, or null when none is open or it is not from the library. */
    val videoId: Long? get() = videoUri?.let(::mediaStoreIdOf)

    /**
     * True while the video plays, or is about to as soon as it has buffered. False when it is paused or finished.
     * A buffering video counts as playing, so pausing it keeps it from starting once the data is there.
     */
    val isPlaying: Boolean
    val positionMs: Long
    val durationMs: Long
    val playbackSpeed: Float
    val isLooping: Boolean
    val hasEnded: Boolean

    /** Why the open video cannot play, or null while nothing went wrong. Cleared when a video opens. */
    val playbackError: PlaybackError?

    /** Details of the open video, or null when none is open. Refreshed by [refreshVideoInfo]. */
    val videoInfo: VideoInfo?

    /** Width divided by height of the picture as shown, or null until the video size is known. */
    val videoAspectRatio: Float?

    /** The audio tracks of the open video that can be played. Empty when none is open. */
    val audioTracks: List<TrackOption>

    /** The subtitle tracks of the open video, including files added with [addSubtitleFile]. */
    val subtitleTracks: List<TrackOption>

    /** True while no subtitle track is shown. */
    val subtitlesOff: Boolean get() = subtitleTracks.none { it.selected }

    // Settings, kept on the device.
    /** How far the skip buttons jump, in seconds. */
    val skipSeconds: Int
    val autoHideControls: Boolean
    val autoHideSeconds: Int
    val fadeControls: Boolean

    /** True once the app has asked for the video permission, so it does not ask again on every start. */
    val storagePermissionAsked: Boolean

    /** Opens a video and plays it. The video that is open already carries on, unless it failed to play: then it is tried again. */
    fun open(uri: Uri)

    /** Opens a video from the library. */
    fun open(video: VideoItem) = open(video.uri)

    /** Stops playback and closes the video, leaving no video open. */
    fun close()

    /** Plays the video. A finished video starts again from the beginning. */
    fun play()

    /** Pauses the video. Nothing happens when it is paused already. */
    fun pause()

    /** Pauses a playing video, and plays a paused or finished one. */
    fun togglePlayPause() = if (isPlaying) pause() else play()
    fun seekTo(positionMs: Long)

    /** Jumps [deltaMs] from the current position, staying inside the video. */
    fun skipBy(deltaMs: Long)
    fun changePlaybackSpeed(speed: Float)
    fun toggleLoop()
    fun stepFrame(forward: Boolean)

    /** Plays the audio track named [id], one of [audioTracks]. */
    fun selectAudioTrack(id: String)

    /** Shows the subtitle track named [id], one of [subtitleTracks], or no subtitles for null. */
    fun selectSubtitleTrack(id: String?)

    /**
     * Adds the subtitle file at [uri] to the open video and shows it. The video carries on from where it was.
     * Returns false, and changes nothing, when no video is open or the file is not a subtitle format the player reads.
     */
    fun addSubtitleFile(uri: Uri): Boolean

    fun changeSkipSeconds(seconds: Int)
    fun changeAutoHideControls(enabled: Boolean)
    fun changeAutoHideSeconds(seconds: Int)
    fun changeFadeControls(enabled: Boolean)
    fun markStoragePermissionAsked()

    /**
     * Scrubbing mode makes rapid seeks cheap, so the picture follows a dragged seek bar:
     * seeks land on the nearest keyframe and the player does not wait for each one to finish.
     * Turn it off again for frame-exact seeks. With [exact] the seeks stay frame-exact while scrubbing,
     * slower but the picture shown is the one the position names, so nothing jumps when the drag ends.
     */
    fun changeScrubbingMode(enabled: Boolean, exact: Boolean = false)

    /** Copies the engine's position and duration into the observable state. */
    fun refreshProgress()

    /** Reads the video's details and the real frame rate from the player. Cheap enough to call often. */
    fun refreshVideoInfo()

    companion object {
        const val DEFAULT_SPEED = 1f
        val AVAILABLE_SPEEDS = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
    }
}
