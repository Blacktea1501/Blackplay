package dev.blacktea.videoplayer.controller

import dev.blacktea.videoplayer.model.FolderItem
import dev.blacktea.videoplayer.model.VideoItem

/** How the library lists its videos. */
enum class LibrarySort { NEWEST, OLDEST, NAME, LONGEST, LARGEST }

/** How the library lists its folders. */
enum class FolderSort { NEWEST, NAME, MOST_VIDEOS }

/**
 * The name of the Favorites folder, which is not a real folder: it lists the videos marked with a heart,
 * wherever they are stored. The character in front keeps it apart from any folder on the device.
 */
const val FAVORITES_FOLDER = "\u0000favorites"

private const val OTHER_FOLDER_LABEL = "Other"
private const val FAVORITES_LABEL = "Favorites"

/**
 * The name of a folder to show people, in English. The app passes its own function that translates
 * the two names that are not folder names, [FAVORITES_FOLDER] and the empty name of videos outside any folder.
 */
fun defaultFolderLabel(folderName: String): String = when (folderName) {
    FAVORITES_FOLDER -> FAVORITES_LABEL
    "" -> OTHER_FOLDER_LABEL
    else -> folderName
}

internal fun comparatorFor(order: LibrarySort): Comparator<VideoItem> = when (order) {
    LibrarySort.NEWEST -> compareByDescending<VideoItem> { it.addedSeconds }.thenBy { it.id }
    LibrarySort.OLDEST -> compareBy<VideoItem> { it.addedSeconds }.thenBy { it.id }
    LibrarySort.NAME -> compareBy<VideoItem, String>(String.CASE_INSENSITIVE_ORDER) { it.title }.thenBy { it.id }
    LibrarySort.LONGEST -> compareByDescending<VideoItem> { it.durationMs }.thenBy { it.id }
    LibrarySort.LARGEST -> compareByDescending<VideoItem> { it.sizeBytes }.thenBy { it.id }
}

internal fun folderComparatorFor(order: FolderSort): Comparator<FolderItem> {
    val newestFirst = comparatorFor(LibrarySort.NEWEST)
    val byName = compareBy<FolderItem, String>(String.CASE_INSENSITIVE_ORDER) { it.label }
    return when (order) {
        FolderSort.NEWEST -> Comparator<FolderItem> { a, b -> newestFirst.compare(a.cover, b.cover) }.then(byName)
        FolderSort.NAME -> byName
        FolderSort.MOST_VIDEOS -> compareByDescending<FolderItem> { it.videoCount }.then(byName)
    }
}
