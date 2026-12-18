package dev.blacktea.videoplayer.util

import java.util.Locale

private const val KB = 1024.0
private const val MB = KB * 1024
private const val GB = MB * 1024

/** A file size for people: "512 B", "48 KB", "4.8 MB", "1.2 GB". */
fun formatFileSize(bytes: Long): String {
    val size = bytes.coerceAtLeast(0).toDouble()
    return when {
        size >= GB -> String.format(Locale.US, "%.1f GB", size / GB)
        size >= MB -> String.format(Locale.US, "%.1f MB", size / MB)
        size >= KB -> String.format(Locale.US, "%.0f KB", size / KB)
        else -> String.format(Locale.US, "%.0f B", size)
    }
}

/** The usual name of a resolution: "4K", "1080p", "720p". Empty when the size is unknown. Works for portrait video too. */
fun formatResolutionLabel(width: Int, height: Int): String {
    val long = maxOf(width, height)
    val short = minOf(width, height)
    return when {
        long <= 0 || short <= 0 -> ""
        long >= 3840 -> "4K"
        long >= 2560 -> "1440p"
        long >= 1920 -> "1080p"
        long >= 1280 -> "720p"
        long >= 854 -> "480p"
        else -> "${short}p"
    }
}

/** The line under a video's title: resolution and size, e.g. "1080p · 4.8 MB". */
fun formatVideoDetails(width: Int, height: Int, sizeBytes: Long): String =
    listOf(formatResolutionLabel(width, height), if (sizeBytes > 0) formatFileSize(sizeBytes) else "")
        .filter { it.isNotEmpty() }
        .joinToString(" · ")

/** "1 folder" or "3 folders". */
fun formatFolderCount(count: Int): String = if (count == 1) "1 folder" else "$count folders"

/** "1 video" or "12 videos". */
fun formatVideoCount(count: Int): String = if (count == 1) "1 video" else "$count videos"
