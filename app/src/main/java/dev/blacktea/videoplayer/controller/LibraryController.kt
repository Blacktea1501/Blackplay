package dev.blacktea.videoplayer.controller

import android.content.IntentSender
import android.graphics.Bitmap
import androidx.compose.foundation.text.input.*
import androidx.compose.runtime.*
import dev.blacktea.videoplayer.model.*
import dev.blacktea.videoplayer.util.formatVideoCount
import kotlinx.coroutines.*

/** How the library lists its videos. */
enum class LibrarySort { NEWEST, OLDEST, NAME, LONGEST, LARGEST }

/** How the library lists its folders. */
enum class FolderSort { NEWEST, NAME, MOST_VIDEOS }

/**
 * The name of the Favorites folder, which is not a real folder: it lists the videos marked with a heart,
 * wherever they are stored. The character in front keeps it apart from any folder on the device.
 */
const val FAVORITES_FOLDER = "\u0000favorites"

/** How far a list is scrolled: the first item in view, and how far into it the list is. */
data class ScrollPosition(val firstVisibleItem: Int = 0, val offset: Int = 0)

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

    /** What the search box says while it is empty. */
    val searchHint: String
        get() = if (showingFolders) "Search folders" else "Search videos"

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

    /** The ids of the videos picked for moving or deleting. Selecting is on while this is not empty. */
    var selectedIds by mutableStateOf<Set<Long>>(emptySet())
        private set

    /** True while videos are being picked: a tap then adds or removes a video instead of playing it. */
    val selecting: Boolean
        get() = selectedIds.isNotEmpty()

    /** Whether videos can be picked at all: only where Android allows changing them (Android 11 and up). */
    val canSelect: Boolean
        get() = library.canManage

    /** The picked videos. */
    val selectedVideos: List<VideoItem>
        get() = allVideos.filter { it.id in selectedIds }

    /** True while the dialog for choosing the folder to move to is shown. */
    var moveDialogVisible by mutableStateOf(false)
        private set

    /** The name typed for a new folder. The dialog edits it directly. */
    val newFolderState = TextFieldState()

    /** A change that waits for Android's permission dialog, or null. The view shows the dialog, then calls [onRequestResult]. */
    var request by mutableStateOf<LibraryRequest?>(null)
        private set

    /** Videos waiting to be handed to Android's share sheet, or null. The view shows the sheet, then calls [onShareLaunched]. */
    var shareRequest by mutableStateOf<List<VideoItem>?>(null)
        private set

    /** A short note for the user about what just happened. The view shows it, then calls [onMessageShown]. */
    var message by mutableStateOf<String?>(null)
        private set

    /** Told which videos went to the trash, so the player can close one that was open. */
    var onVideosTrashed: (Set<Long>) -> Unit = {}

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
            if (!present.containsAll(selectedIds)) selectedIds = selectedIds.filterTo(HashSet()) { it in present }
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
        selectedIds = emptySet()
        onQueryChanged("")
        scrollPositions.remove(folderScrollKey(name))
        folder = name
    }

    /** Back from a folder to the list of folders. The search is cleared too, so the folders show. */
    fun onFolderClosed() {
        selectedIds = emptySet()
        folder?.let { scrollPositions.remove(folderScrollKey(it)) }
        folder = null
        onQueryChanged("")
    }

    /**
     * A video card was tapped. While videos are being picked this adds or removes the video and
     * returns false; otherwise it returns true, meaning the view should play the video.
     */
    fun onVideoClicked(video: VideoItem): Boolean {
        if (!selecting) return true
        toggleSelected(video.id)
        return false
    }

    /**
     * A video card was held, or a finger held down and dragged across it: it is picked (and picking starts),
     * where Android allows changing videos. A video that is picked already stays picked, so dragging over
     * cards only ever adds; a tap removes one.
     */
    fun onVideoHeld(videoId: Long) {
        if (!library.canManage || videoId in selectedIds || videos.none { it.id == videoId }) return
        selectedIds = selectedIds + videoId
    }

    /** Picks every listed video, or none when all of them are picked already. */
    fun onSelectAllClicked() {
        val ids = videos.mapTo(HashSet()) { it.id }
        selectedIds = if (selectedIds.containsAll(ids)) emptySet() else ids
    }

    fun onSelectionCleared() {
        selectedIds = emptySet()
    }

    private fun toggleSelected(id: Long) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    /**
     * The folders the picked videos can move to: every folder except those the picked videos all are in already.
     * Android only allows videos under DCIM, Movies and Pictures; for a folder elsewhere (such as Download/Holiday)
     * the videos go to a folder of the same name under Movies, which the library shows as the same folder.
     */
    val moveDestinations: List<FolderItem>
        get() {
            val picked = selectedVideos
            return folderItems.filter { folder -> destinationPath(folder) != null && picked.any { it.folder != folder.name } }
        }

    /** What the dialog shows under a destination: its video count, and where the videos really go when that is not the folder itself. */
    fun destinationDetails(folder: FolderItem): String {
        val count = formatVideoCount(folder.videoCount)
        return if (isMovable(folder.path)) count else "$count · saved in ${destinationPath(folder)?.trimEnd('/')}"
    }

    /** The path the videos of a move to [folder] get, or null when no allowed path exists for it. */
    private fun destinationPath(folder: FolderItem): String? {
        if (isMovable(folder.path)) return folder.path
        val name = cleanFolderName(folder.name)
        return if (name.isEmpty()) null else "$NEW_FOLDER_ROOT/$name/"
    }

    /** The typed folder name with characters Android does not allow removed. Empty when nothing usable was typed. */
    val newFolderName: String
        get() = cleanFolderName(newFolderState.text.toString())

    val canCreateFolder: Boolean
        get() = newFolderName.isNotEmpty()

    /** The Move button: asks where to move the picked videos. */
    fun onMoveClicked() {
        if (!selecting || request != null) return
        newFolderState.setTextAndPlaceCursorAtEnd("")
        moveDialogVisible = true
    }

    fun onMoveDialogDismissed() {
        moveDialogVisible = false
    }

    /** An existing folder was chosen as the place to move to. */
    fun onMoveDestinationChosen(folder: FolderItem) {
        startMove(destinationPath(folder) ?: return, folder.label)
    }

    /** The typed name was confirmed: a new folder, or the folder of that name when there is one. */
    fun onNewFolderConfirmed() {
        val name = newFolderName
        if (name.isEmpty()) return
        val existing = moveDestinations.firstOrNull { it.label.equals(name, ignoreCase = true) }
        val existingPath = existing?.let(::destinationPath)
        if (existing != null && existingPath != null) startMove(existingPath, existing.label) else startMove("$NEW_FOLDER_ROOT/$name/", name)
    }

    private fun isMovable(path: String) = path.substringBefore('/') in VIDEO_ROOTS

    private fun startMove(relativePath: String, label: String) {
        moveDialogVisible = false
        request = LibraryRequest.Move(selectedVideos, relativePath, label)
    }

    /** The Share button: the picked videos are offered to other apps. */
    fun onShareClicked() {
        if (!selecting || request != null) return
        shareRequest = selectedVideos
    }

    /** The view has opened the share sheet. Picking ends, so the videos are not left marked behind it. */
    fun onShareLaunched() {
        shareRequest = null
        selectedIds = emptySet()
    }

    /** The Delete button: asks Android to move the picked videos to the trash. */
    fun onDeleteClicked() {
        if (!selecting || request != null) return
        request = LibraryRequest.Trash(selectedVideos)
    }

    /** The dialog Android should show for the waiting [request], or null when there is none or it cannot be made. */
    fun requestSender(): IntentSender? = when (val waiting = request) {
        is LibraryRequest.Trash -> library.trashRequest(waiting.videos)
        is LibraryRequest.Move -> library.writeRequest(waiting.videos)
        null -> null
    }

    /** The user answered Android's dialog. Nothing changes when it was refused. */
    fun onRequestResult(granted: Boolean) {
        val answered = request ?: return
        if (!granted) {
            request = null
            return
        }
        when (answered) {
            is LibraryRequest.Trash -> {
                finishRequest("${formatVideoCount(answered.videos.size)} moved to the trash")
                onVideosTrashed(answered.videos.mapTo(HashSet()) { it.id })
            }
            is LibraryRequest.Move -> scope.launch {
                val moved = library.move(answered.videos, answered.relativePath)
                finishRequest(
                    when {
                        moved == 0 -> "Could not move the videos"
                        moved < answered.videos.size -> "Moved $moved of ${answered.videos.size} videos to ${answered.folderLabel}"
                        else -> "Moved ${formatVideoCount(moved)} to ${answered.folderLabel}"
                    },
                )
            }
        }
    }

    private fun finishRequest(note: String) {
        request = null
        selectedIds = emptySet()
        message = note
        refresh()
    }

    fun onMessageShown() {
        message = null
    }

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

    /**
     * Where each list was scrolled to, so it comes back there after a video was played or a folder
     * was left. Not kept for search results, which change with every word.
     */
    private val scrollPositions = HashMap<String, ScrollPosition>()

    /** The key of the list on screen for [onScrollPositionChanged] and [scrollPositionOf], or null for search results. */
    val scrollKey: String?
        get() = when {
            folder != null -> folderScrollKey(folder!!)
            query.isBlank() -> FOLDERS_SCROLL_KEY
            else -> null
        }

    /** Where the list under [key] was left, or the top if it was never scrolled. */
    fun scrollPositionOf(key: String?): ScrollPosition = key?.let(scrollPositions::get) ?: ScrollPosition()

    /** The view reports where the list under [key] is scrolled to. */
    fun onScrollPositionChanged(key: String?, firstVisibleItem: Int, offset: Int) {
        if (key != null) scrollPositions[key] = ScrollPosition(firstVisibleItem, offset)
    }

    private fun searchWords(): List<String> = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }

    private fun folderScrollKey(name: String) = "folder:$name"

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

    /** Removes the characters Android does not allow in a folder name, tidies spaces and cuts it to a sensible length. */
    private fun cleanFolderName(raw: String): String =
        raw.replace(ILLEGAL_NAME_CHARACTERS, "").replace(Regex("\\s+"), " ").trim().take(MAX_FOLDER_NAME_LENGTH).trim().trim('.')

    private fun labelOf(folderName: String): String = when (folderName) {
        FAVORITES_FOLDER -> FAVORITES_LABEL
        "" -> OTHER_FOLDER_LABEL
        else -> folderName
    }

    /** Whether [video] belongs to the folder named [name], the Favorites folder included. */
    private fun isIn(video: VideoItem, name: String?): Boolean =
        if (name == FAVORITES_FOLDER) video.id in favoriteIds else video.folder == name

    private fun isInOpenFolder(video: VideoItem): Boolean = folder == null || isIn(video, folder)

    private fun folderComparatorFor(order: FolderSort): Comparator<FolderItem> {
        val newestFirst = comparatorFor(LibrarySort.NEWEST)
        val byName = compareBy<FolderItem, String>(String.CASE_INSENSITIVE_ORDER) { it.label }
        return when (order) {
            FolderSort.NEWEST -> Comparator<FolderItem> { a, b -> newestFirst.compare(a.cover, b.cover) }.then(byName)
            FolderSort.NAME -> byName
            FolderSort.MOST_VIDEOS -> compareByDescending<FolderItem> { it.videoCount }.then(byName)
        }
    }

    private fun comparatorFor(order: LibrarySort): Comparator<VideoItem> = when (order) {
        LibrarySort.NEWEST -> compareByDescending<VideoItem> { it.addedSeconds }.thenBy { it.id }
        LibrarySort.OLDEST -> compareBy<VideoItem> { it.addedSeconds }.thenBy { it.id }
        LibrarySort.NAME -> compareBy<VideoItem, String>(String.CASE_INSENSITIVE_ORDER) { it.title }.thenBy { it.id }
        LibrarySort.LONGEST -> compareByDescending<VideoItem> { it.durationMs }.thenBy { it.id }
        LibrarySort.LARGEST -> compareByDescending<VideoItem> { it.sizeBytes }.thenBy { it.id }
    }

    private companion object {
        const val OTHER_FOLDER_LABEL = "Other"
        const val FAVORITES_LABEL = "Favorites"
        const val FOLDERS_SCROLL_KEY = "folders"

        /** Android only lets videos live under these top folders. */
        val VIDEO_ROOTS = setOf("DCIM", "Movies", "Pictures")

        /** New folders are made here. */
        const val NEW_FOLDER_ROOT = "Movies"
        const val MAX_FOLDER_NAME_LENGTH = 60
        val ILLEGAL_NAME_CHARACTERS = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")
    }
}
