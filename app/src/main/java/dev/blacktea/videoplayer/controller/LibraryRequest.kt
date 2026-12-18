package dev.blacktea.videoplayer.controller

import dev.blacktea.videoplayer.model.VideoItem

/** A change to videos that waits for Android's own permission dialog. The view shows the dialog and reports the answer. */
sealed interface LibraryRequest {
    val videos: List<VideoItem>

    /** Move [videos] to the system trash. */
    data class Trash(override val videos: List<VideoItem>) : LibraryRequest

    /** Move [videos] into the folder [relativePath], which people know as [folderLabel]. */
    data class Move(override val videos: List<VideoItem>, val relativePath: String, val folderLabel: String) : LibraryRequest
}
