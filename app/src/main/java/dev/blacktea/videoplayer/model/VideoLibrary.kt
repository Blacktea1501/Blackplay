package dev.blacktea.videoplayer.model

import android.graphics.Bitmap

/**
 * The videos on the device. The controller works against this interface, which lets tests
 * replace the real storage with a fake list.
 */
interface VideoLibrary {
    /** Every video the app may see. Empty without the storage permission. */
    suspend fun loadVideos(): List<VideoItem>

    /** A small picture for [video], or null if none can be made. Safe to call from many places at once. */
    suspend fun thumbnailFor(video: VideoItem): Bitmap?
}
