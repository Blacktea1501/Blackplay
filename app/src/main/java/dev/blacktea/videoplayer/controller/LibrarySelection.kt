package dev.blacktea.videoplayer.controller

import android.content.IntentSender
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.blacktea.videoplayer.model.FolderItem
import dev.blacktea.videoplayer.model.VideoItem
import dev.blacktea.videoplayer.model.VideoLibrary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** Android only lets videos live under these top folders. */
private val VIDEO_ROOTS = setOf("DCIM", "Movies", "Pictures")

/** New folders are made here. */
private const val NEW_FOLDER_ROOT = "Movies"
private const val MAX_FOLDER_NAME_LENGTH = 60
private val ILLEGAL_NAME_CHARACTERS = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")

/**
 * Picking videos in the library, and what can be done with the picked ones: move, share and delete.
 * Reached as `controller.selection`. What the library shows is asked for through [allVideos], [listedVideos]
 * and [folders], and [refresh] reads the list again after a change. [onTrashed] is told which videos went to the trash.
 */
class LibrarySelection internal constructor(
    private val library: VideoLibrary,
    private val scope: CoroutineScope,
    private val allVideos: () -> List<VideoItem>,
    private val listedVideos: () -> List<VideoItem>,
    private val folders: () -> List<FolderItem>,
    private val refresh: () -> Unit,
    private val onTrashed: (Set<Long>) -> Unit,
) {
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
        get() = allVideos().filter { it.id in selectedIds }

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
    var message by mutableStateOf<LibraryNote?>(null)
        private set

    /** The selection bar's close button, or Back while picking: picking ends. */
    fun onCancelled() = clear()

    /** Ends picking, for when another folder opens. */
    internal fun clear() {
        selectedIds = emptySet()
    }

    /** Drops picked videos that are no longer in the library, [present] being the ids of those that are. */
    internal fun keepOnly(present: Set<Long>) {
        if (!present.containsAll(selectedIds)) selectedIds = selectedIds.filterTo(HashSet()) { it in present }
    }

    /**
     * A video card was tapped. While videos are being picked this adds or removes the video and returns true.
     * Otherwise it returns false, and the tap plays the video: see [LibraryController.onVideoClicked].
     */
    internal fun togglePicked(video: VideoItem): Boolean {
        if (!selecting) return false
        toggleSelected(video.id)
        return true
    }

    /**
     * A video card was held, or a finger held down and dragged across it: it is picked (and picking starts),
     * where Android allows changing videos. A video that is picked already stays picked, so dragging over
     * cards only ever adds; a tap removes one.
     */
    fun onVideoHeld(videoId: Long) {
        if (!library.canManage || videoId in selectedIds || listedVideos().none { it.id == videoId }) return
        selectedIds = selectedIds + videoId
    }

    /** True when every listed video is picked, so the select-all button offers to pick none. */
    val allSelected: Boolean
        get() = listedVideos().all { it.id in selectedIds }

    /** Picks every listed video, or none when all of them are picked already. */
    fun onSelectAllClicked() {
        selectedIds = if (allSelected) emptySet() else listedVideos().mapTo(HashSet()) { it.id }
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
            return folders().filter { folder -> destinationPath(folder) != null && picked.any { it.folder != folder.name } }
        }

    /** What the dialog shows under a destination: its video count, and where the videos really go when that is not the folder itself. */
    fun destinationDetails(folder: FolderItem): DestinationDetails =
        DestinationDetails(folder.videoCount, if (isMovable(folder.path)) null else destinationPath(folder)?.trimEnd('/'))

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
                finishRequest(LibraryNote.Trashed(answered.videos.size))
                onTrashed(answered.videos.mapTo(HashSet()) { it.id })
            }
            is LibraryRequest.Move -> scope.launch {
                val moved = library.move(answered.videos, answered.relativePath)
                finishRequest(
                    if (moved == 0) LibraryNote.MoveFailed else LibraryNote.Moved(moved, answered.videos.size, answered.folderLabel),
                )
            }
        }
    }

    private fun finishRequest(note: LibraryNote) {
        request = null
        selectedIds = emptySet()
        message = note
        refresh()
    }

    fun onMessageShown() {
        message = null
    }

    /** Removes the characters Android does not allow in a folder name, tidies spaces and cuts it to a sensible length. */
    private fun cleanFolderName(raw: String): String =
        raw.replace(ILLEGAL_NAME_CHARACTERS, "").replace(Regex("\\s+"), " ").trim().take(MAX_FOLDER_NAME_LENGTH).trim().trim('.')
}
