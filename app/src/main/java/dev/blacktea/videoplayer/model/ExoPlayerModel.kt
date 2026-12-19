package dev.blacktea.videoplayer.model

import android.content.Context
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import androidx.compose.runtime.*
import androidx.annotation.OptIn
import androidx.media3.common.*
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.*
import androidx.media3.exoplayer.analytics.AnalyticsListener
import dev.blacktea.videoplayer.util.subtitleMimeType

/**
 * The real [PlayerModel], playing videos with ExoPlayer.
 *
 * It holds the observable playback state and owns the [ExoPlayer], the frame stepper and the
 * saved settings. It knows nothing about screens or user gestures. Call from the main thread.
 */
@OptIn(UnstableApi::class)
class ExoPlayerModel(context: Context) : PlayerModel {
    private val appContext = context.applicationContext
    /** The player, read-only for the view to render its picture. Inside this class it is the full [ExoPlayer]. */
    val videoPlayer: Player
        field = ExoPlayer.Builder(appContext).build()

    private val stepper = FrameStepper(videoPlayer)
    private val settings = PlayerSettings(appContext)
    private var decoderName: String? = null

    // For measuring the real frame rate: the rendered-frame count at the last sample.
    private var lastRenderedCount = 0
    private var lastSampleMs = 0L
    private var renderedFps = 0f

    /** Width divided by height of the picture as shown, or null until the video size is known. */
    override val videoAspectRatio: Float?
        get() {
            val size = videoPlayer.videoSize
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
    override var playbackError by mutableStateOf<PlaybackError?>(null)
        private set
    override var audioTracks by mutableStateOf<List<TrackOption>>(emptyList())
        private set
    override var subtitleTracks by mutableStateOf<List<TrackOption>>(emptyList())
        private set

    /** Subtitle files added to the open video, in the order they were added. */
    private val subtitleFiles = mutableListOf<MediaItem.SubtitleConfiguration>()

    /** The id of a subtitle file that was just added and should be shown as soon as the player lists it. */
    private var subtitleToShow: String? = null

    private val playerListener = object : Player.Listener {
        override fun onTracksChanged(tracks: Tracks) {
            audioTracks = trackOptions(tracks, C.TRACK_TYPE_AUDIO)
            subtitleTracks = trackOptions(tracks, C.TRACK_TYPE_TEXT)
            showAddedSubtitle(tracks)
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            updateIsPlaying()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            hasEnded = playbackState == Player.STATE_ENDED
            updateIsPlaying()
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            isLooping = repeatMode == Player.REPEAT_MODE_ONE
        }

        override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
            playbackSpeed = playbackParameters.speed
        }

        override fun onPlayerError(error: PlaybackException) {
            playbackError = error.toPlaybackError()
        }
    }

    init {
        videoPlayer.addListener(playerListener)
        videoPlayer.addAnalyticsListener(object : AnalyticsListener {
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
        if (uri == videoUri && playbackError == null) return
        stepper.cancelPendingSteps()
        forgetSubtitleFiles()
        videoUri = uri
        playbackError = null
        positionMs = 0L
        durationMs = 0L
        videoPlayer.setMediaItem(MediaItem.fromUri(uri))
        videoPlayer.prepare()
        videoPlayer.playWhenReady = true
    }

    override fun close() {
        stepper.cancelPendingSteps()
        forgetSubtitleFiles()
        videoPlayer.stop()
        videoPlayer.clearMediaItems()
        videoUri = null
        videoInfo = null
        positionMs = 0L
        durationMs = 0L
        hasEnded = false
        playbackError = null
    }

    override fun play() {
        if (videoPlayer.playbackState == Player.STATE_ENDED) seekTo(0L)
        videoPlayer.play()
    }

    override fun pause() {
        videoPlayer.pause()
    }

    /**
     * Playing, as the controls mean it: the player wants to play and has a video it can play. ExoPlayer's own
     * isPlaying is false while it buffers, which would let a pause during buffering go unnoticed.
     */
    private fun updateIsPlaying() {
        val state = videoPlayer.playbackState
        isPlaying = videoPlayer.playWhenReady && (state == Player.STATE_BUFFERING || state == Player.STATE_READY)
    }

    override fun seekTo(positionMs: Long) {
        stepper.cancelPendingSteps()
        this.positionMs = positionMs
        videoPlayer.seekTo(positionMs)
    }

    override fun changeSkipSeconds(seconds: Int) = settings.changeSkipSeconds(seconds)

    override fun changeAutoHideControls(enabled: Boolean) = settings.changeAutoHideControls(enabled)

    override fun changeAutoHideSeconds(seconds: Int) = settings.changeAutoHideSeconds(seconds)

    override fun changeFadeControls(enabled: Boolean) = settings.changeFadeControls(enabled)

    override fun markStoragePermissionAsked() = settings.markStoragePermissionAsked()

    /** Jumps [deltaMs] from the current position, staying inside the video. */
    override fun skipBy(deltaMs: Long) {
        val end = videoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: Long.MAX_VALUE
        seekTo((videoPlayer.currentPosition + deltaMs).coerceIn(0L, end))
    }

    override fun changePlaybackSpeed(speed: Float) {
        videoPlayer.setPlaybackSpeed(speed)
    }

    override fun toggleLoop() {
        videoPlayer.repeatMode = if (isLooping) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE
    }

    override fun stepFrame(forward: Boolean) = stepper.step(forward)

    override fun selectAudioTrack(id: String) = selectTrack(C.TRACK_TYPE_AUDIO, id)

    override fun selectSubtitleTrack(id: String?) {
        if (id != null) return selectTrack(C.TRACK_TYPE_TEXT, id)
        subtitleToShow = null
        videoPlayer.trackSelectionParameters = videoPlayer.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            .build()
    }

    override fun addSubtitleFile(uri: Uri): Boolean {
        val video = videoUri ?: return false
        val name = displayNameOf(uri)
        val mimeType = subtitleMimeType(name) ?: return false
        val id = "$ADDED_SUBTITLE_ID_PREFIX${subtitleFiles.size}"
        subtitleFiles += MediaItem.SubtitleConfiguration.Builder(uri).setMimeType(mimeType).setLabel(name).setId(id).build()
        subtitleToShow = id
        // The player only reads subtitle files when it prepares a media item, so it prepares the same video again, at the same spot.
        videoPlayer.setMediaItem(mediaItemWithSubtitles(video), videoPlayer.currentPosition)
        videoPlayer.prepare()
        return true
    }

    private fun mediaItemWithSubtitles(video: Uri) =
        MediaItem.Builder().setUri(video).setSubtitleConfigurations(subtitleFiles.toList()).build()

    private fun forgetSubtitleFiles() {
        subtitleFiles.clear()
        subtitleToShow = null
        audioTracks = emptyList()
        subtitleTracks = emptyList()
        // A new video starts from the player's own choice of tracks, but a subtitle switched off stays off.
        videoPlayer.trackSelectionParameters = videoPlayer.trackSelectionParameters.buildUpon().clearOverrides().build()
    }

    /** Makes the player use track [trackId] of [type], and turns that type on if it was switched off. */
    private fun selectTrack(type: Int, trackId: String) {
        val (groupIndex, trackIndex) = trackId.split(':').mapNotNull(String::toIntOrNull).takeIf { it.size == 2 } ?: return
        val group = videoPlayer.currentTracks.groups.getOrNull(groupIndex) ?: return
        if (group.type != type || trackIndex !in 0 until group.length) return
        videoPlayer.trackSelectionParameters = videoPlayer.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(type, false)
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, trackIndex))
            .build()
    }

    /** Lists the tracks of [type] that the device can play. The id is the group and track position, which stays valid while these tracks are current. */
    private fun trackOptions(tracks: Tracks, type: Int): List<TrackOption> =
        tracks.groups.withIndex()
            .filter { (_, group) -> group.type == type }
            .flatMap { (groupIndex, group) ->
                (0 until group.length).filter(group::isTrackSupported).map { trackIndex ->
                    val format = group.getTrackFormat(trackIndex)
                    TrackOption(
                        id = "$groupIndex:$trackIndex",
                        language = format.language,
                        label = format.label,
                        channelCount = format.channelCount.takeIf { type == C.TRACK_TYPE_AUDIO && it > 0 },
                        selected = group.isTrackSelected(trackIndex),
                    )
                }
            }

    /** Once the player lists a subtitle file that was just added, shows it. */
    private fun showAddedSubtitle(tracks: Tracks) {
        val wanted = subtitleToShow ?: return
        // Merging the file with the video puts the source's position in front of the id, as in "1:added-subtitle-0".
        val groupIndex = tracks.groups.indexOfFirst {
            it.type == C.TRACK_TYPE_TEXT && it.length > 0 && it.getTrackFormat(0).id.let { id -> id == wanted || id?.endsWith(":$wanted") == true }
        }
        if (groupIndex < 0) return
        subtitleToShow = null
        selectTrack(C.TRACK_TYPE_TEXT, "$groupIndex:0")
    }

    /** The name of the file at [uri], for its extension and for the menu. */
    private fun displayNameOf(uri: Uri): String {
        val fromProvider = runCatching {
            appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        return fromProvider ?: uri.lastPathSegment.orEmpty()
    }

    override fun changeScrubbingMode(enabled: Boolean, exact: Boolean) {
        if (enabled) {
            // Tuned for a dragged seek bar: no audio, no waiting for frames that will be replaced.
            videoPlayer.scrubbingModeParameters =
                ScrubbingModeParameters.Builder()
                    .setDisabledTrackTypes(setOf(C.TRACK_TYPE_AUDIO))
                    .setShouldIncreaseCodecOperatingRate(true)
                    .setAllowSkippingMediaCodecFlush(true)
                    .setAllowSkippingKeyFrameReset(true)
                    .setUseDecodeOnlyFlag(true)
                    .build()
        }
        videoPlayer.isScrubbingModeEnabled = enabled
        // Scrubbing seeks land on the nearest keyframe, unless asked to stay exact. Frame-exact again once it ends.
        videoPlayer.setSeekParameters(if (enabled && !exact) SeekParameters.CLOSEST_SYNC else SeekParameters.EXACT)
    }

    /** Copies the engine's position and duration into the observable state. */
    override fun refreshProgress() {
        positionMs = videoPlayer.currentPosition
        durationMs = videoPlayer.duration.takeIf { it != C.TIME_UNSET } ?: 0L
    }

    private companion object {
        const val FPS_SAMPLE_MS = 1000L
        const val ADDED_SUBTITLE_ID_PREFIX = "added-subtitle-"
    }

    /** Reads the video's details and the real frame rate from the player. Cheap enough to call often. */
    override fun refreshVideoInfo() {
        val video = videoPlayer.videoFormat
        if (video == null) {
            videoInfo = null
            return
        }
        val audio = videoPlayer.audioFormat
        val counters = videoPlayer.videoDecoderCounters?.also { it.ensureUpdated() }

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

    /** Media3 groups its error codes by thousands: 2xxx reading the input, 3xxx parsing it, 4xxx decoding it. */
    private fun PlaybackException.toPlaybackError(): PlaybackError = when (errorCode / 1000) {
        2 -> PlaybackError.UNREADABLE
        3, 4 -> PlaybackError.UNSUPPORTED
        else -> PlaybackError.OTHER
    }

    private fun Format.dynamicRange(): DynamicRange = when (colorInfo?.colorTransfer) {
        C.COLOR_TRANSFER_ST2084 -> DynamicRange.HDR10
        C.COLOR_TRANSFER_HLG -> DynamicRange.HLG
        else -> DynamicRange.SDR
    }

    fun release() {
        videoPlayer.removeListener(playerListener)
        videoPlayer.release()
    }
}
