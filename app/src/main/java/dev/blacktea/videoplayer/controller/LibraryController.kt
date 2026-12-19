package dev.blacktea.videoplayer.controller

import android.content.IntentSender
import android.graphics.Bitmap
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.*
import dev.blacktea.videoplayer.model.*
import kotlinx.coroutines.*

/**
 * The controller of the video library: loads the list, and decides which videos are shown for
 * the current search, folder and sort order. The view calls the `on...` functions and only reads the state.
 */
class LibraryController(
    private val library: VideoLibrary,
    private val scope: CoroutineScope,
    private val pinnedStore: PinnedFolderStore = MemoryPinnedFolderStore(),
    private val favoriteStore: FavoriteStore = MemoryFavoriteStore(),
    private val sortStore: SortStore = MemorySortStore(),
    /** The name of a folder to show people. The app passes one in the user's language. */
    private val labelOf: (folderName: String) -> String = ::defaultFolderLabel,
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
    var sort by mutableStateOf(sortStore.sort)
        private set

    /** The names of the folders pinned to the top of the folder list. */
    var pinnedFolders by mutableStateOf(pinnedStore.load())
        private set

    /** The folder whose menu (pin or unpin) is open, or null. */
    var folderMenu by mutableStateOf<String?>(null)
        private set

    /** The order of the folder list. */
    var folderSort by mutableStateOf(sortStore.folderSort)
        private set

    /** The ids of the videos marked as favorite. */
    var favoriteIds by mutableStateOf(favoriteStore.load())
        private set

    /** The folder that is open, or null at the top level, where the folders are listed. */
    var folder by mutableStateOf<String?>(null)
        private set
    var sortMenuVisible by mutableStateOf(false)
        private set

    /** True once the list has scrolled past its header, so the search row also carries the back and sort buttons. */
    var compactHeader by mutableStateOf(false)
        private set

    /** True while the library lists folders: none is open. The search then looks for folders, not videos. */
    val showingFolders: Boolean
        get() = folder == null

    /** True while something is searched for. */
    val searching: Boolean
        get() = query.isNotBlank()

    /** The name of the open folder to show people, or null at the top level. */
    val folderLabel: String?
        get() = folder?.let(labelOf)

    /** The folders that hold videos, the one with the newest video first. */
    val folderItems: List<FolderItem> by derivedStateOf {
        val newestFirst = comparatorFor(LibrarySort.NEWEST)
        allVideos.groupBy { it.folder }
            .map { (name, videos) ->
                FolderItem(name = name, label = labelOf(name), videoCount = videos.size, cover = videos.minWith(newestFirst))
            }
            .sortedWith(folderComparatorFor(FolderSort.NEWEST))
    }

    /** The [folderItems] whose name fits the search, or all of them without a search. Pinned folders come first, then the chosen [folderSort] order. */
    val matchingFolders: List<FolderItem> by derivedStateOf {
        val words = searchWords()
        (listOfNotNull(favoritesItem) + folderItems)
            .filter { item -> words.all { item.label.lowercase().contains(it) } }
            .sortedWith(
                compareByDescending<FolderItem> { it.name == FAVORITES_FOLDER }
                    .thenByDescending { it.name in pinnedFolders }
                    .then(folderComparatorFor(folderSort)),
            )
    }

    /** The Favorites folder as a card in the folder list, or null while no video is a favorite. */
    private val favoritesItem: FolderItem? by derivedStateOf {
        val favorites = allVideos.filter { it.id in favoriteIds }
        if (favorites.isEmpty()) null
        else FolderItem(FAVORITES_FOLDER, labelOf(FAVORITES_FOLDER), favorites.size, favorites.minWith(comparatorFor(LibrarySort.NEWEST)))
    }

    /** True when the list on screen, folders or videos, has something to show. */
    val hasResults: Boolean
        get() = if (showingFolders) matchingFolders.isNotEmpty() else videos.isNotEmpty()

    /**
     * The videos to show: the open folder, or all folders when none is open, with the search applied,
     * in the chosen order. At the top level without a search the view lists [folderItems] instead.
     */
    val videos: List<VideoItem> by derivedStateOf {
        val words = searchWords()
        val matching = allVideos.filter { video ->
            isInOpenFolder(video) &&
                words.all { video.title.lowercase().contains(it) || (folder == null && video.folder.lowercase().contains(it)) }
        }
        matching.sortedWith(comparatorFor(sort))
    }

    private val selection = LibrarySelection(
        library = library,
        scope = scope,
        allVideos = { allVideos },
        listedVideos = { videos },
        folders = { folderItems },
        refresh = ::refresh,
        onTrashed = { onVideosTrashed(it) },
    )
    private val scrollMemory = ScrollMemory()

    // Picking videos, and moving, sharing and deleting the picked ones: see LibrarySelection.
    val selectedIds: Set<Long> get() = selection.selectedIds
    val selecting: Boolean get() = selection.selecting
    val allSelected: Boolean get() = selection.allSelected
    val canSelect: Boolean get() = selection.canSelect
    val selectedVideos: List<VideoItem> get() = selection.selectedVideos
    val moveDialogVisible: Boolean get() = selection.moveDialogVisible
    val newFolderState: TextFieldState get() = selection.newFolderState
    val request: LibraryRequest? get() = selection.request
    val shareRequest: List<VideoItem>? get() = selection.shareRequest
    val message: LibraryNote? get() = selection.message
    val moveDestinations: List<FolderItem> get() = selection.moveDestinations
    val newFolderName: String get() = selection.newFolderName
    val canCreateFolder: Boolean get() = selection.canCreateFolder

    /** Told which videos went to the trash, so the player can close one that was open. */
    var onVideosTrashed: (Set<Long>) -> Unit = {}

    /** Told which video was tapped to play it, so the player can open it. */
    var onVideoChosen: (VideoItem) -> Unit = {}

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
            // Videos that are gone, trashed or moved away elsewhere can no longer be picked.
            val present = found.mapTo(HashSet()) { it.id }
            selection.keepOnly(present)
            // A folder that no longer holds videos must not leave the list empty.
            if (found.isNotEmpty() && !present.containsAll(favoriteIds)) {
                favoriteIds = favoriteIds.filterTo(HashSet()) { it in present }
                favoriteStore.save(favoriteIds)
            }
            if (folder != null && found.none { isIn(it, folder) }) folder = null
            loaded = true
            loading = false
        }
    }

    fun onQueryChanged(text: String) {
        queryState.setTextAndPlaceCursorAtEnd(text)
    }

    /** A folder card was tapped: its videos show, from the top. The search was for folders, so it is cleared. */
    fun onFolderOpened(name: String) {
        selection.clear()
        onQueryChanged("")
        scrollMemory.forgetFolder(name)
        folder = name
    }

    /** Back from a folder to the list of folders. The search is cleared too, so the folders show. */
    fun onFolderClosed() {
        selection.clear()
        folder?.let(scrollMemory::forgetFolder)
        folder = null
        onQueryChanged("")
    }

    /** A video card was tapped: while videos are picked it is picked or unpicked, otherwise it plays. */
    fun onVideoClicked(video: VideoItem) {
        if (selection.onVideoClicked(video)) onVideoChosen(video)
    }
    fun onVideoHeld(videoId: Long) = selection.onVideoHeld(videoId)
    fun onSelectAllClicked() = selection.onSelectAllClicked()
    fun onSelectionCleared() = selection.clear()
    fun destinationDetails(folder: FolderItem): DestinationDetails = selection.destinationDetails(folder)
    fun onMoveClicked() = selection.onMoveClicked()
    fun onMoveDialogDismissed() = selection.onMoveDialogDismissed()
    fun onMoveDestinationChosen(folder: FolderItem) = selection.onMoveDestinationChosen(folder)
    fun onNewFolderConfirmed() = selection.onNewFolderConfirmed()
    fun onShareClicked() = selection.onShareClicked()
    fun onShareLaunched() = selection.onShareLaunched()
    fun onDeleteClicked() = selection.onDeleteClicked()
    fun requestSender(): IntentSender? = selection.requestSender()
    fun onRequestResult(granted: Boolean) = selection.onRequestResult(granted)
    fun onMessageShown() = selection.onMessageShown()

    /**
     * The videos Next and Previous move through for the open video [videoId]: the videos of its folder,
     * in the chosen order. Empty when the video is not in the library.
     */
    fun playlistAround(videoId: Long?): List<VideoItem> {
        // Played from the Favorites folder: go on with the favorites.
        if (folder == FAVORITES_FOLDER && videoId in favoriteIds) return allVideos.filter { it.id in favoriteIds }.sortedWith(comparatorFor(sort))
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

    /** The key of the list on screen for [onScrollPositionChanged] and [scrollPositionOf], or null for search results. */
    val scrollKey: String?
        get() = scrollMemory.keyFor(folder, query)

    /** Where the list under [key] was left, or the top if it was never scrolled. */
    fun scrollPositionOf(key: String?): ScrollPosition = scrollMemory.positionOf(key)

    /** The view reports where the list under [key] is scrolled to. */
    fun onScrollPositionChanged(key: String?, firstVisibleItem: Int, offset: Int) = scrollMemory.set(key, firstVisibleItem, offset)

    private fun searchWords(): List<String> = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }

    fun onSortButtonClicked() {
        sortMenuVisible = !sortMenuVisible
    }

    fun onSortMenuDismissed() {
        sortMenuVisible = false
    }

    fun onSortSelected(selected: LibrarySort) {
        sort = selected
        sortStore.sort = selected
        sortMenuVisible = false
    }

    fun isPinned(folderName: String): Boolean = folderName in pinnedFolders

    /** A folder card was held: its menu opens. */
    fun onFolderHeld(name: String) {
        // The Favorites folder always comes first, so there is nothing to pin.
        if (name != FAVORITES_FOLDER) folderMenu = name
    }

    fun isFavorite(videoId: Long): Boolean = videoId in favoriteIds

    /** The heart on a video card was tapped: the video joins or leaves the Favorites folder. Nothing is copied. */
    fun onFavoriteToggled(videoId: Long) {
        favoriteIds = if (videoId in favoriteIds) favoriteIds - videoId else favoriteIds + videoId
        favoriteStore.save(favoriteIds)
        // With no favorite left the Favorites folder is gone, so leave it.
        if (folder == FAVORITES_FOLDER && favoriteIds.isEmpty()) onFolderClosed()
    }

    fun onFolderMenuDismissed() {
        folderMenu = null
    }

    /** Pin or unpin from the folder's menu. */
    fun onPinToggled(name: String) {
        pinnedFolders = if (name in pinnedFolders) pinnedFolders - name else pinnedFolders + name
        pinnedStore.save(pinnedFolders)
        folderMenu = null
    }

    fun onFolderSortSelected(selected: FolderSort) {
        folderSort = selected
        sortStore.folderSort = selected
        sortMenuVisible = false
    }

    /** A small picture of [video] for its card. */
    suspend fun thumbnailFor(video: VideoItem): Bitmap? = library.thumbnailFor(video)

    /** Whether [video] belongs to the folder named [name], the Favorites folder included. */
    private fun isIn(video: VideoItem, name: String?): Boolean =
        if (name == FAVORITES_FOLDER) video.id in favoriteIds else video.folder == name

    private fun isInOpenFolder(video: VideoItem): Boolean = folder == null || isIn(video, folder)
}
