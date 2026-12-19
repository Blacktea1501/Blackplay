package dev.blacktea.videoplayer.model

import android.content.Context
import dev.blacktea.videoplayer.controller.FolderSort
import dev.blacktea.videoplayer.controller.LibrarySort

/** Where the chosen sort orders are kept, so the library opens the way it was left. A fake one lets tests run without a device. */
interface SortStore {
    var sort: LibrarySort
    var folderSort: FolderSort
}

/** Keeps the sort orders on the device, so they survive restarts. */
class PreferencesSortStore(context: Context) : SortStore {
    private val prefs = context.applicationContext.getSharedPreferences("library_state", Context.MODE_PRIVATE)

    override var sort: LibrarySort
        get() = prefs.getString(KEY_SORT, null)?.let { name -> LibrarySort.entries.firstOrNull { it.name == name } } ?: LibrarySort.NEWEST
        set(value) = prefs.edit().putString(KEY_SORT, value.name).apply()

    override var folderSort: FolderSort
        get() = prefs.getString(KEY_FOLDER_SORT, null)?.let { name -> FolderSort.entries.firstOrNull { it.name == name } } ?: FolderSort.NEWEST
        set(value) = prefs.edit().putString(KEY_FOLDER_SORT, value.name).apply()

    private companion object {
        const val KEY_SORT = "video_sort"
        const val KEY_FOLDER_SORT = "folder_sort"
    }
}

/** Keeps the sort orders only while the app runs. */
class MemorySortStore(override var sort: LibrarySort = LibrarySort.NEWEST, override var folderSort: FolderSort = FolderSort.NEWEST) : SortStore
