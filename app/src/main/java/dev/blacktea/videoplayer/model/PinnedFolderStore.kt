package dev.blacktea.videoplayer.model

import android.content.Context

/** Where the pinned folders are kept. A fake one lets tests run without a device. */
interface PinnedFolderStore {
    /** The names of the pinned folders. */
    fun load(): Set<String>

    fun save(names: Set<String>)
}

/** Keeps the pinned folders on the device, so they survive restarts. */
class PreferencesPinnedFolderStore(context: Context) : PinnedFolderStore {
    private val prefs = context.applicationContext.getSharedPreferences("library_state", Context.MODE_PRIVATE)

    override fun load(): Set<String> = prefs.getStringSet(KEY_PINNED, emptySet())?.toSet() ?: emptySet()

    override fun save(names: Set<String>) {
        prefs.edit().putStringSet(KEY_PINNED, names).apply()
    }

    private companion object {
        const val KEY_PINNED = "pinned_folders"
    }
}

/** Keeps the pinned folders only while the app runs. */
class MemoryPinnedFolderStore(private var names: Set<String> = emptySet()) : PinnedFolderStore {
    override fun load(): Set<String> = names

    override fun save(names: Set<String>) {
        this.names = names
    }
}
