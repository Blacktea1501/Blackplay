package dev.blacktea.videoplayer.util

import java.math.*

/**
 * Formats a playback speed for display: `1x`, `0.5x`, `2.3x`.
 * Rounds to two decimals so float noise such as 2.3000002 never shows.
 */
fun formatSpeed(speed: Float): String {
    val rounded = BigDecimal(speed.toString()).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros()
    return "${rounded.toPlainString()}x"
}
