package dev.blacktea.videoplayer.model

/** A folder that holds videos, as the library lists it. Plain data. */
data class FolderItem(
    /** The folder name as stored on the videos. Empty for videos that sit in no named folder. */
    val name: String,
    /** The name to show people: [name], or a stand-in when it is empty. */
    val label: String,
    val videoCount: Int,
    /** The video whose picture stands for the folder: the newest one. */
    val cover: VideoItem,
) {
    /** Where the folder is in the storage, e.g. "Movies/Holiday/", taken from the cover video. Empty when unknown. */
    val path: String get() = cover.relativePath
}
