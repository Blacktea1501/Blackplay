package dev.blacktea.videoplayer.model

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * The model: what is playing, and the playback operations on it.
 *
 * It holds the observable playback state and owns the [ExoPlayer], the frame stepper and the
 * preview loader. It knows nothing about screens or user gestures. Call from the main thread.
 */
class PlayerModel(context: Context) {
    private val appContext = context.applicationContext
    private val exoPlayer = ExoPlayer.Builder(appContext).build()
    private val stepper = FrameStepper(exoPlayer)
    private var previewLoader: FramePreviewLoader? = null
    private val settings = PlayerSettings(appContext)

    /** The player, read-only, for the view to render its picture. */
    val videoPlayer: Player get() = exoPlayer

    var videoUri by mutableStateOf<Uri?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set
    /** How far the skip buttons jump, in seconds. */
    val skipSeconds: Int get() = settings.skipSeconds

    var playbackSpeed by mutableFloatStateOf(DEFAULT_SPEED)
        private set
    var isLooping by mutableStateOf(false)
        private set
    var hasEnded by mutableStateOf(false)
        private set

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            this@PlayerModel.isPlaying = isPlaying
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            hasEnded = playbackState == Player.STATE_ENDED
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            isLooping = repeatMode == Player.REPEAT_MODE_ONE
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            playbackSpeed = playbackParameters.speed
        }
    }

    init {
        exoPlayer.addListener(playerListener)
    }

    fun open(uri: Uri) {
        if (uri == videoUri) return
        stepper.cancelPendingSteps()
        videoUri = uri
        positionMs = 0L
        durationMs = 0L
        previewLoader?.close()
        previewLoader = FramePreviewLoader(appContext, uri)
        exoPlayer.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    fun togglePlayPause() {
        when {
            isPlaying -> exoPlayer.pause()
            // Pressing play on a finished video starts it again from the beginning.
            exoPlayer.playbackState == Player.STATE_ENDED -> {
                seekTo(0L)
                exoPlayer.play()
            }
            else -> exoPlayer.play()
        }
    }

    fun seekTo(positionMs: Long) {
        stepper.cancelPendingSteps()
        this.positionMs = positionMs
        exoPlayer.seekTo(positionMs)
    }

    fun changeSkipSeconds(seconds: Int) = settings.changeSkipSeconds(seconds)

    /** Jumps [deltaMs] from the current position, staying inside the video. */
    fun skipBy(deltaMs: Long) {
        val end = exoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: Long.MAX_VALUE
        seekTo((exoPlayer.currentPosition + deltaMs).coerceIn(0L, end))
    }

    fun changePlaybackSpeed(speed: Float) {
        exoPlayer.setPlaybackSpeed(speed)
    }

    fun toggleLoop() {
        exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
    }

    fun stepFrame(forward: Boolean) = stepper.step(forward)

    /** A small preview frame near [positionMs], or null if there is none. */
    suspend fun previewFrameAt(positionMs: Long): Bitmap? = previewLoader?.frameAt(positionMs)

    /** Copies the engine's position and duration into the observable state. */
    fun refreshProgress() {
        positionMs = exoPlayer.currentPosition
        durationMs = exoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: 0L
    }

    companion object {
        const val DEFAULT_SPEED = 1f
        val AVAILABLE_SPEEDS = listOf(0.25f, 0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
    }

    fun release() {
        exoPlayer.removeListener(playerListener)
        previewLoader?.close()
        exoPlayer.release()
    }
}
