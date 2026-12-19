package dev.blacktea.videoplayer.util

import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import dev.blacktea.videoplayer.model.DynamicRange
import java.math.*
import java.util.Locale

/** Names a video resolution the usual way, e.g. 1920x1080 -> "1920×1080 (1080p)". Null when the size is unknown. */
fun formatResolution(width: Int, height: Int): String? {
    if (width <= 0 || height <= 0) return null
    return "$width×$height (${minOf(width, height).let { if (it >= 2160) "4K" else "${it}p" }})"
}

fun formatFps(fps: Float): String {
    val rounded = BigDecimal(fps.toString()).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
    return "${rounded.toPlainString()} fps"
}

fun formatBitrate(bitsPerSecond: Int): String =
    if (bitsPerSecond >= 1_000_000) {
        String.format(Locale.US, "%.1f Mbps", bitsPerSecond / 1_000_000f)
    } else {
        String.format(Locale.US, "%d kbps", bitsPerSecond / 1000)
    }

/** A readable codec name for a MIME type such as `video/avc`. */
@OptIn(UnstableApi::class)
fun formatCodec(mimeType: String): String = when (mimeType) {
    MimeTypes.VIDEO_H264 -> "H.264 (AVC)"
    MimeTypes.VIDEO_H265 -> "H.265 (HEVC)"
    MimeTypes.VIDEO_AV1 -> "AV1"
    MimeTypes.VIDEO_VP9 -> "VP9"
    MimeTypes.VIDEO_VP8 -> "VP8"
    MimeTypes.AUDIO_AAC -> "AAC"
    MimeTypes.AUDIO_AC3 -> "Dolby Digital (AC-3)"
    MimeTypes.AUDIO_E_AC3 -> "Dolby Digital Plus (E-AC-3)"
    MimeTypes.AUDIO_OPUS -> "Opus"
    MimeTypes.AUDIO_VORBIS -> "Vorbis"
    MimeTypes.AUDIO_MPEG -> "MP3"
    else -> mimeType.substringAfter('/')
}

fun formatDynamicRange(range: DynamicRange): String = when (range) {
    DynamicRange.SDR -> "SDR"
    DynamicRange.HDR10 -> "HDR10 (PQ)"
    DynamicRange.HLG -> "HDR (HLG)"
}

/** The name of a surround layout, "5.1" or "7.1". Null for other counts, which the view words in the user's language. */
fun formatChannels(channels: Int): String? = when (channels) {
    6 -> "5.1"
    8 -> "7.1"
    else -> null
}
