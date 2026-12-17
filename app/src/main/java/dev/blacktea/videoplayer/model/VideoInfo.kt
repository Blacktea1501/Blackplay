package dev.blacktea.videoplayer.model

enum class DynamicRange { SDR, HDR10, HLG }

/** What the player knows about the video that is open right now. Null values are unknown. */
data class VideoInfo(
    val width: Int,
    val height: Int,
    /** Frame rate stored in the file. */
    val frameRate: Float?,
    /** Frames per second actually shown, measured over the last second. */
    val renderedFps: Float,
    val droppedFrames: Int,
    val videoMimeType: String?,
    val decoderName: String?,
    val bitrate: Int?,
    val dynamicRange: DynamicRange,
    val durationMs: Long,
    val audioMimeType: String?,
    val audioChannels: Int?,
    val audioSampleRate: Int?,
)
