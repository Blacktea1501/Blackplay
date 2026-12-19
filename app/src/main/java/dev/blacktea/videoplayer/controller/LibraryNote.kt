package dev.blacktea.videoplayer.controller

/** A short note for the user about what just happened in the library. The view turns it into text in the user's language. */
sealed interface LibraryNote {
    /** [count] videos went to the trash. */
    data class Trashed(val count: Int) : LibraryNote

    /** [moved] of [total] videos were moved to the folder known as [folderLabel]. */
    data class Moved(val moved: Int, val total: Int, val folderLabel: String) : LibraryNote

    /** None of the videos could be moved. */
    data object MoveFailed : LibraryNote
}

/** What the move dialog shows under a destination: its video count, and where the videos really go when that is not the folder itself. */
data class DestinationDetails(val videoCount: Int, val savedIn: String?)
