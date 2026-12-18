package dev.blacktea.videoplayer.controller

import android.graphics.Bitmap
import androidx.compose.foundation.text.input.*
import androidx.compose.runtime.*
import dev.blacktea.videoplayer.model.*
import kotlinx.coroutines.*

/** How the library lists its videos. */
enum class LibrarySort { NEWEST, OLDEST, NAME, LONGEST, LARGEST }

/**
 * The controller of the video library: loads the list, and decides which videos are shown for
 * the current search, folder and sort order. The view calls the `on...` functions and only reads the state.
 */
class LibraryController(
    private val library: VideoLibrary,
    private val scope: CoroutineScope,
) {
    /** Every video found, in no particular order. */
    var allVideos by mutableStateOf<List<VideoItem>>(emptyList())
        private set

    /** True while the list is being read and nothing has been read yet. */
    var loading by mutableStateOf(false)
        private set

    /** True once the list was read at least once, so "no videos" can be told apart from "not read yet". */
    var loaded by mutableStateOf(false)
        private set

    /** Whether the app may read the device's videos. Set by [onAccessChecked]. */
    var hasAccess by mutableStateOf(false)
        private set

    /** The text of the search box. The box edits it directly. */
    val queryState = TextFieldState()

    /** The search text. */
    val query: String get() = queryState.text.toString()
    var sort by mutableStateOf(LibrarySort.NEWEST)
        private set

    /** The folder that is open, or null at the top level, where the folders are listed. */
    var folder by mutableStateOf<String?>(null)
        private set
    var sortMenuVisible by mutableStateOf(false)
        private set

    /** True once the list has scrolled past its header, so the search row also carries the back and sort buttons. */
    var compactHeader by mutableStateOf(false)
        private set

    /** True while the library lists folders: none is open and nothing is searched for. */
    val showingFolders: Boolean
        get() = folder == null && query.isBlank()

    /** The name of the open folder to show people, or null at the top level. */
    val folderLabel: String?
        get() = folder?.let(::labelOf)

    /** The folders that hold videos, the one with the newest video first. */
    val folderItems: List<FolderItem> by derivedStateOf {
        val newestFirst = comparatorFor(LibrarySort.NEWEST)
        allVideos.groupBy { it.folder }
            .map { (name, videos) ->
                FolderItem(name = name, label = labelOf(name), videoCount = videos.size, cover = videos.minWith(newestFirst))
            }
            .sortedWith(Comparator<FolderItem> { a, b -> newestFirst.compare(a.cover, b.cover) }.thenBy { it.label.lowercase() })
    }

    /**
     * The videos to show: the open folder, or all folders when none is open, with the search applied,
     * in the chosen order. At the top level without a search the view lists [folderItems] instead.
     */
    val videos: List<VideoItem> by derivedStateOf {
        val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val matching = allVideos.filter { video ->
            (folder == null || video.folder == folder) &&
                words.all { video.title.lowercase().contains(it) || video.folder.lowercase().contains(it) }
        }
        matching.sortedWith(comparatorFor(sort))
    }

    private var loadJob: Job? = null

    /**
     * The view tells the controller whether the storage permission is granted. Call it when the app
     * opens and each time it comes back to the front: the user may have changed the permission meanwhile.
     */
    fun onAccessChecked(granted: Boolean) {
        hasAccess = granted
        if (granted) {
            refresh()
        } else {
            loadJob?.cancel()
            allVideos = emptyList()
            loading = false
            loaded = true
        }
    }

    /** Reads the list again. The list on screen stays until the new one is ready. */
    fun refresh() {
        loadJob?.cancel()
        loading = !loaded
        loadJob = scope.launch {
            val found = library.loadVideos()
            allVideos = found
            // A folder that no longer holds videos must not leave the list empty.
            if (folder != null && found.none { it.folder == folder }) folder = null
            loaded = true
            loading = false
        }
    }

    fun onQueryChanged(text: String) {
        queryState.setTextAndPlaceCursorAtEnd(text)
    }

    /** A folder card was tapped: its videos show. */
    fun onFolderOpened(name: String) {
        folder = name
    }

    /** Back from a folder to the list of folders. The search is cleared too, so the folders show. */
    fun onFolderClosed() {
        folder = null
        onQueryChanged("")
    }

    /**
     * The videos Next and Previous move through for the open video [videoId]: the videos of its folder,
     * in the chosen order. Empty when the video is not in the library.
     */
    fun playlistAround(videoId: Long?): List<VideoItem> {
        val inFolder = allVideos.firstOrNull { it.id == videoId }?.folder ?: return emptyList()
        return allVideos.filter { it.folder == inFolder }.sortedWith(comparatorFor(sort))
    }

    /**
     * The view reports where the video list is. [firstVisibleItem] is the index of the first item in view;
     * item 0 is the header (title and the count or sort row). Once it has scrolled out of view,
     * its buttons move up into the search row, so they stay in reach.
     */
    fun onListScrolled(firstVisibleItem: Int) {
        compactHeader = firstVisibleItem > 0
    }

    fun onSortButtonClicked() {
        sortMenuVisible = !sortMenuVisible
    }

    fun onSortMenuDismissed() {
        sortMenuVisible = false
    }

    fun onSortSelected(selected: LibrarySort) {
        sort = selected
        sortMenuVisible = false
    }

    /** A small picture of [video] for its card. */
    suspend fun thumbnailFor(video: VideoItem): Bitmap? = library.thumbnailFor(video)

    private fun labelOf(folderName: String): String = folderName.ifEmpty { OTHER_FOLDER_LABEL }

    private fun comparatorFor(order: LibrarySort): Comparator<VideoItem> = when (order) {
        LibrarySort.NEWEST -> compareByDescending<VideoItem> { it.addedSeconds }.thenBy { it.id }
        LibrarySort.OLDEST -> compareBy<VideoItem> { it.addedSeconds }.thenBy { it.id }
        LibrarySort.NAME -> compareBy<VideoItem, String>(String.CASE_INSENSITIVE_ORDER) { it.title }.thenBy { it.id }
        LibrarySort.LONGEST -> compareByDescending<VideoItem> { it.durationMs }.thenBy { it.id }
        LibrarySort.LARGEST -> compareByDescending<VideoItem> { it.sizeBytes }.thenBy { it.id }
    }

    private companion object {
        const val OTHER_FOLDER_LABEL = "Other"
    }
}
