package dev.blacktea.videoplayer.model

import android.content.IntentSender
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

    /** Whether videos can be moved and deleted. Android asks the user for each change, which needs Android 11 or newer. */
    val canManage: Boolean

    /** Android's own dialog that asks to move [videos] to the trash, to be launched by the view. Null if it cannot be made. */
    fun trashRequest(videos: List<VideoItem>): IntentSender?

    /** Android's own dialog that asks for permission to change [videos], to be launched by the view. Null if it cannot be made. */
    fun writeRequest(videos: List<VideoItem>): IntentSender?

    /**
     * Moves [videos], which the user already allowed through [writeRequest], into the folder [relativePath]
     * (for example `Movies/Holiday/`). Returns how many were moved.
     */
    suspend fun move(videos: List<VideoItem>, relativePath: String): Int
}
