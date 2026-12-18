package dev.blacktea.videoplayer.model

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.ScrubbingModeParameters
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.exoplayer.analytics.AnalyticsListener

/**
 * The real [PlayerModel], playing videos with ExoPlayer.
 *
 * It holds the observable playback state and owns the [ExoPlayer], the frame stepper and the
 * It knows nothing about screens or user gestures. Call from the main thread.
 */
class ExoPlayerModel(context: Context) : PlayerModel {
    private val appContext = context.applicationContext
    private val exoPlayer = ExoPlayer.Builder(appContext).build()
    private val stepper = FrameStepper(exoPlayer)
    private val settings = PlayerSettings(appContext)
    private var decoderName: String? = null

    // For measuring the real frame rate: the rendered-frame count at the last sample.
    private var lastRenderedCount = 0
    private var lastSampleMs = 0L
    private var renderedFps = 0f

    /** The player, read-only, for the view to render its picture. */
    val videoPlayer: Player get() = exoPlayer

    /** Width divided by height of the picture as shown, or null until the video size is known. */
    override val videoAspectRatio: Float?
        get() {
            val size = exoPlayer.videoSize
            if (size.width == 0 || size.height == 0) return null
            return size.width * size.pixelWidthHeightRatio / size.height
        }

    override var videoUri by mutableStateOf<Uri?>(null)
        private set
    override var isPlaying by mutableStateOf(false)
        private set
    override var positionMs by mutableLongStateOf(0L)
        private set
    override var durationMs by mutableLongStateOf(0L)
        private set
    /** How far the skip buttons jump, in seconds. */
    override val skipSeconds: Int get() = settings.skipSeconds
    override val autoHideControls: Boolean get() = settings.autoHideControls
    override val autoHideSeconds: Int get() = settings.autoHideSeconds
    override val fadeControls: Boolean get() = settings.fadeControls
    override val storagePermissionAsked: Boolean get() = settings.storagePermissionAsked

    override var playbackSpeed by mutableFloatStateOf(PlayerModel.DEFAULT_SPEED)
        private set
    override var isLooping by mutableStateOf(false)
        private set

    /** Details of the open video, or null when none is open. Refreshed by [refreshVideoInfo]. */
    override var videoInfo by mutableStateOf<VideoInfo?>(null)
        private set
    override var hasEnded by mutableStateOf(false)
        private set

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            this@ExoPlayerModel.isPlaying = isPlaying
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
        exoPlayer.addAnalyticsListener(object : AnalyticsListener {
            override fun onVideoDecoderInitialized(
                eventTime: AnalyticsListener.EventTime,
                decoderName: String,
                initializedTimestampMs: Long,
                initializationDurationMs: Long,
            ) {
                this@ExoPlayerModel.decoderName = decoderName
            }
        })
    }

    override fun open(uri: Uri) {
        if (uri == videoUri) return
        stepper.cancelPendingSteps()
        videoUri = uri
        positionMs = 0L
        durationMs = 0L
        exoPlayer.setMediaItem(MediaItem.fromUri(uri))
        exoPlayer.prepare()
        exoPlayer.playWhenReady = true
    }

    override fun close() {
        stepper.cancelPendingSteps()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        videoUri = null
        videoInfo = null
        positionMs = 0L
        durationMs = 0L
        hasEnded = false
    }

    override fun togglePlayPause() {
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

    override fun seekTo(positionMs: Long) {
        stepper.cancelPendingSteps()
        this.positionMs = positionMs
        exoPlayer.seekTo(positionMs)
    }

    override fun changeSkipSeconds(seconds: Int) = settings.changeSkipSeconds(seconds)

    override fun changeAutoHideControls(enabled: Boolean) = settings.changeAutoHideControls(enabled)

    override fun changeAutoHideSeconds(seconds: Int) = settings.changeAutoHideSeconds(seconds)

    override fun changeFadeControls(enabled: Boolean) = settings.changeFadeControls(enabled)

    override fun markStoragePermissionAsked() = settings.markStoragePermissionAsked()

    /** Jumps [deltaMs] from the current position, staying inside the video. */
    override fun skipBy(deltaMs: Long) {
        val end = exoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: Long.MAX_VALUE
        seekTo((exoPlayer.currentPosition + deltaMs).coerceIn(0L, end))
    }

    override fun changePlaybackSpeed(speed: Float) {
        exoPlayer.setPlaybackSpeed(speed)
    }

    override fun toggleLoop() {
        exoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
    }

    override fun stepFrame(forward: Boolean) = stepper.step(forward)

    override fun changeScrubbingMode(enabled: Boolean) {
        if (enabled) {
            // Tuned for a dragged seek bar: no audio, no waiting for frames that will be replaced.
            exoPlayer.setScrubbingModeParameters(
                ScrubbingModeParameters.Builder()
                    .setDisabledTrackTypes(setOf(C.TRACK_TYPE_AUDIO))
                    .setShouldIncreaseCodecOperatingRate(true)
                    .setAllowSkippingMediaCodecFlush(true)
                    .setAllowSkippingKeyFrameReset(true)
                    .setUseDecodeOnlyFlag(true)
                    .build(),
            )
        }
        exoPlayer.setScrubbingModeEnabled(enabled)
        // Scrubbing seeks land on the nearest keyframe. Frame-exact again once it ends.
        exoPlayer.setSeekParameters(if (enabled) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT)
    }

    /** Copies the engine's position and duration into the observable state. */
    override fun refreshProgress() {
        positionMs = exoPlayer.currentPosition
        durationMs = exoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: 0L
    }

    private companion object {
        const val FPS_SAMPLE_MS = 1000L
    }

    /** Reads the video's details and the real frame rate from the player. Cheap enough to call often. */
    override fun refreshVideoInfo() {
        val video = exoPlayer.videoFormat
        if (video == null) {
            videoInfo = null
            return
        }
        val audio = exoPlayer.audioFormat
        val counters = exoPlayer.videoDecoderCounters?.also { it.ensureUpdated() }

        val now = SystemClock.elapsedRealtime()
        val rendered = counters?.renderedOutputBufferCount ?: 0
        if (now - lastSampleMs >= FPS_SAMPLE_MS) {
            val elapsedMs = now - lastSampleMs
            // The count restarts at zero when the decoder is recreated, hence the lower bound.
            renderedFps = if (lastSampleMs == 0L) 0f else (rendered - lastRenderedCount).coerceAtLeast(0) * 1000f / elapsedMs
            lastRenderedCount = rendered
            lastSampleMs = now
        }

        videoInfo = VideoInfo(
            width = video.width,
            height = video.height,
            frameRate = video.frameRate.takeIf { it > 0f },
            renderedFps = renderedFps,
            droppedFrames = counters?.droppedBufferCount ?: 0,
            videoMimeType = video.sampleMimeType,
            decoderName = decoderName,
            bitrate = video.averageBitrate.takeIf { it > 0 } ?: video.bitrate.takeIf { it > 0 },
            dynamicRange = video.dynamicRange(),
            durationMs = durationMs,
            audioMimeType = audio?.sampleMimeType,
            audioChannels = audio?.channelCount?.takeIf { it > 0 },
            audioSampleRate = audio?.sampleRate?.takeIf { it > 0 },
        )
    }

    private fun Format.dynamicRange(): DynamicRange = when (colorInfo?.colorTransfer) {
        C.COLOR_TRANSFER_ST2084 -> DynamicRange.HDR10
        C.COLOR_TRANSFER_HLG -> DynamicRange.HLG
        else -> DynamicRange.SDR
    }

    fun release() {
        exoPlayer.removeListener(playerListener)
        exoPlayer.release()
    }
}
