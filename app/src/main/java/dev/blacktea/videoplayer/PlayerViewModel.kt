package dev.blacktea.videoplayer

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.blacktea.videoplayer.controller.FAVORITES_FOLDER
import dev.blacktea.videoplayer.controller.LibraryController
import dev.blacktea.videoplayer.controller.PlayerController
import dev.blacktea.videoplayer.model.*

/**
 * Creates the model and the controllers and keeps them alive while Android recreates the activity
 * (dark mode, language or font size changes), so the video carries on instead of starting again.
 */
class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    val model = ExoPlayerModel(app)
    val library = LibraryController(
        MediaStoreVideoLibrary(app),
        viewModelScope,
        PreferencesPinnedFolderStore(app),
        PreferencesFavoriteStore(app),
        PreferencesSortStore(app),
    ) { name -> folderLabel(app, name) }
    val controller = PlayerController(model, viewModelScope, playlist = { library.playlistAround(model.videoId) })
        .also { library.onVideosTrashed = it::onVideosRemoved }

    /** The activity is gone for good: the player gives its decoders back. The scope is cancelled by the ViewModel itself. */
    override fun onCleared() {
        model.release()
    }
}

/** The name of a folder to show people: the two names that are no real folders are translated, other folders show as they are called. */
private fun folderLabel(context: Context, name: String): String = when (name) {
    FAVORITES_FOLDER -> context.getString(R.string.folder_favorites)
    "" -> context.getString(R.string.folder_other)
    else -> name
}
