package dev.blacktea.videoplayer.model

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.MediaItem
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

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            this@PlayerModel.isPlaying = isPlaying
        }
    }

    init {
        exoPlayer.addListener(playerListener)
    }

    fun open(uri: Uri) {
        if (uri == videoUri) return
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
        if (isPlaying) exoPlayer.pause() else exoPlayer.play()
    }

    fun seekTo(positionMs: Long) {
        this.positionMs = positionMs
        exoPlayer.seekTo(positionMs)
    }

    fun stepFrame(forward: Boolean) = stepper.step(forward)

    /** A small preview frame near [positionMs], or null if there is none. */
    suspend fun previewFrameAt(positionMs: Long): Bitmap? = previewLoader?.frameAt(positionMs)

    /** Copies the engine's position and duration into the observable state. */
    fun refreshProgress() {
        positionMs = exoPlayer.currentPosition
        durationMs = exoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: 0L
    }

    fun release() {
        exoPlayer.removeListener(playerListener)
        previewLoader?.close()
        exoPlayer.release()
    }
}
