package dev.blacktea.videoplayer.model

import android.content.Context

/** Where the favorite videos are kept. Only their ids are stored, never a copy of a video. A fake one lets tests run without a device. */
interface FavoriteStore {
    fun load(): Set<Long>

    fun save(ids: Set<Long>)
}

/** Keeps the favorites on the device, so they survive restarts. */
class PreferencesFavoriteStore(context: Context) : FavoriteStore {
    private val prefs = context.applicationContext.getSharedPreferences("library_state", Context.MODE_PRIVATE)

    override fun load(): Set<Long> =
        prefs.getStringSet(KEY_FAVORITES, emptySet()).orEmpty().mapNotNullTo(HashSet()) { it.toLongOrNull() }

    override fun save(ids: Set<Long>) {
        prefs.edit().putStringSet(KEY_FAVORITES, ids.mapTo(HashSet()) { it.toString() }).apply()
    }

    private companion object {
        const val KEY_FAVORITES = "favorite_videos"
    }
}

/** Keeps the favorites only while the app runs. */
class MemoryFavoriteStore(private var ids: Set<Long> = emptySet()) : FavoriteStore {
    override fun load(): Set<Long> = ids

    override fun save(ids: Set<Long>) {
        this.ids = ids
    }
}
