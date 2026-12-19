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
    val isPlaying: Boolean
    val positionMs: Long
    val durationMs: Long
    val playbackSpeed: Float
    val isLooping: Boolean
    val hasEnded: Boolean

    /** Details of the open video, or null when none is open. Refreshed by [refreshVideoInfo]. */
    val videoInfo: VideoInfo?

    /** Width divided by height of the picture as shown, or null until the video size is known. */
    val videoAspectRatio: Float?

    // Settings, kept on the device.
    /** How far the skip buttons jump, in seconds. */
    val skipSeconds: Int
    val autoHideControls: Boolean
    val autoHideSeconds: Int
    val fadeControls: Boolean

    /** True once the app has asked for the video permission, so it does not ask again on every start. */
    val storagePermissionAsked: Boolean

    fun open(uri: Uri)

    /** Opens a video from the library. */
    fun open(video: VideoItem) = open(video.uri)

    /** Stops playback and closes the video, leaving no video open. */
    fun close()

    /** Pauses or plays. Pressing play on a finished video starts it again from the beginning. */
    fun togglePlayPause()
    fun seekTo(positionMs: Long)

    /** Jumps [deltaMs] from the current position, staying inside the video. */
    fun skipBy(deltaMs: Long)
    fun changePlaybackSpeed(speed: Float)
    fun toggleLoop()
    fun stepFrame(forward: Boolean)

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
