package dev.blacktea.videoplayer.view

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import dev.blacktea.videoplayer.R
import dev.blacktea.videoplayer.controller.DestinationDetails
import dev.blacktea.videoplayer.controller.LibraryNote

/** "1 video" or "12 videos", in the user's language. */
@Composable
fun videoCountText(count: Int): String = pluralStringResource(R.plurals.video_count, count, count)

/** "1 folder" or "3 folders", in the user's language. */
@Composable
fun folderCountText(count: Int): String = pluralStringResource(R.plurals.folder_count, count, count)

/** What the move dialog shows under a destination. */
@Composable
fun destinationText(details: DestinationDetails): String {
    val count = videoCountText(details.videoCount)
    return if (details.savedIn == null) count else stringResource(R.string.saved_in, count, details.savedIn)
}

/** The text of a note from the library, for a toast. It is read when the note appears, so it uses the language of that moment. */
fun Context.textOf(note: LibraryNote): String = when (note) {
    is LibraryNote.Trashed -> getString(R.string.message_moved_to_trash, videoCount(note.count))
    is LibraryNote.Moved ->
        if (note.moved < note.total) getString(R.string.message_moved_some, note.moved, note.total, note.folderLabel)
        else getString(R.string.message_moved_all, videoCount(note.moved), note.folderLabel)
    LibraryNote.MoveFailed -> getString(R.string.message_move_failed)
}

private fun Context.videoCount(count: Int): String = resources.getQuantityString(R.plurals.video_count, count, count)
