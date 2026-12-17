package dev.blacktea.videoplayer.util

/** Formats a playback speed for display: `1x`, `0.5x`, `1.25x`. */
fun formatSpeed(speed: Float): String {
    val text = if (speed % 1f == 0f) speed.toInt().toString() else speed.toString()
    return "${text}x"
}
