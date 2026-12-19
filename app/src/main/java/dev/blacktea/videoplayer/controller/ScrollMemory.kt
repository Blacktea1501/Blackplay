package dev.blacktea.videoplayer.controller

private const val FOLDERS_SCROLL_KEY = "folders"

/** How far a list is scrolled: the first item in view, and how far into it the list is. */
data class ScrollPosition(val firstVisibleItem: Int = 0, val offset: Int = 0)

/**
 * Where each list was scrolled to, so it comes back there after a video was played or a folder
 * was left. Not kept for search results, which change with every word.
 */
internal class ScrollMemory {
    private val positions = HashMap<String, ScrollPosition>()

    /** The key of the list on screen: the open [folder], the folder list when there is no search, or null for search results. */
    fun keyFor(folder: String?, query: String): String? = when {
        folder != null -> keyOfFolder(folder)
        query.isBlank() -> FOLDERS_SCROLL_KEY
        else -> null
    }

    /** Where the list under [key] was left, or the top if it was never scrolled. */
    fun positionOf(key: String?): ScrollPosition = key?.let(positions::get) ?: ScrollPosition()

    fun set(key: String?, firstVisibleItem: Int, offset: Int) {
        if (key != null) positions[key] = ScrollPosition(firstVisibleItem, offset)
    }

    /** Forgets where the folder [name] was scrolled to, so it opens at the top. */
    fun forgetFolder(name: String) {
        positions.remove(keyOfFolder(name))
    }

    private fun keyOfFolder(name: String) = "folder:$name"
}
