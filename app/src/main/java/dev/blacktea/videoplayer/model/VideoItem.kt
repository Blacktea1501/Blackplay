package dev.blacktea.videoplayer.model

import android.content.ContentUris
import android.net.Uri
import android.os.Build
import android.provider.MediaStore

/** One video found on the device. Plain data: the video itself is opened through [uri]. */
data class VideoItem(
    /** The MediaStore id. Stable while the file stays where it is. */
    val id: Long,
    /** The file name without its extension. */
    val title: String,
    val durationMs: Long,
    val sizeBytes: Long,
    /** When the file appeared on the device, in seconds since 1970. */
    val addedSeconds: Long,
    val width: Int,
    val height: Int,
    /** The name of the folder the file is in, e.g. "Movies". */
    val folder: String,
    /** The folder's path inside the storage, e.g. "Movies/Holiday/". Empty when Android does not tell (before Android 10). */
    val relativePath: String = "",
) {
    /** The link ExoPlayer opens. Built on demand, so the data class can be created without Android. */
    val uri: Uri get() = ContentUris.withAppendedId(videoCollectionUri(), id)
}

/**
 * The MediaStore id of a video link like [VideoItem.uri], or null for any other link,
 * such as one from the system file picker or from another app's own provider.
 */
fun mediaStoreIdOf(uri: Uri): Long? =
    if (uri.authority == MediaStore.AUTHORITY) uri.lastPathSegment?.toLongOrNull() else null

/** The MediaStore table of videos, on every storage volume where Android allows it. */
fun videoCollectionUri(): Uri =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
    } else {
        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
    }
