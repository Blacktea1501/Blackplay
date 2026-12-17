package dev.blacktea.videoplayer.player

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * Owns the [ExoPlayer] and exposes its state as Compose state, so the UI never has to
 * touch the player directly. Call from the main thread only.
 */
class PlayerController(context: Context) {
    val player: ExoPlayer = ExoPlayer.Builder(context.applicationContext).build()
    private val stepper = FrameStepper(player)

    var videoUri by mutableStateOf<Uri?>(null)
        private set
    var isPlaying by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            this@PlayerController.isPlaying = isPlaying
        }
    }

    init {
        player.addListener(listener)
    }

    fun open(uri: Uri) {
        if (uri == videoUri) return
        videoUri = uri
        positionMs = 0L
        durationMs = 0L
        player.setMediaItem(MediaItem.fromUri(uri))
        player.prepare()
        player.playWhenReady = true
    }

    fun togglePlayPause() {
        if (isPlaying) player.pause() else player.play()
    }

    fun seekTo(positionMs: Long) {
        this.positionMs = positionMs
        player.seekTo(positionMs)
    }

    fun stepFrame(forward: Boolean) = stepper.step(forward)

    /** Copies the player's position and duration into the Compose state. */
    fun updateProgress() {
        positionMs = player.currentPosition
        durationMs = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L
    }

    fun release() {
        player.removeListener(listener)
        player.release()
    }
}

@Composable
fun rememberPlayerController(): PlayerController {
    val context = LocalContext.current
    val controller = remember { PlayerController(context) }
    DisposableEffect(controller) { onDispose { controller.release() } }
    return controller
}
