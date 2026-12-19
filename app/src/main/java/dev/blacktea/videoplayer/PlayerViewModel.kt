package dev.blacktea.videoplayer

import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.core.net.toUri
import androidx.core.os.bundleOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import dev.blacktea.videoplayer.controller.FAVORITES_FOLDER
import dev.blacktea.videoplayer.controller.LibraryController
import dev.blacktea.videoplayer.controller.PlayerController
import dev.blacktea.videoplayer.model.*

/**
 * Creates the model, the settings and the controllers and keeps them alive while Android recreates the activity
 * (dark mode, language or font size changes), so the video carries on instead of starting again.
 *
 * When Android ends the whole process in the background, the open video and its position are saved
 * with [saved] and the video reopens at that position.
 */
class PlayerViewModel(app: Application, saved: SavedStateHandle) : AndroidViewModel(app) {
    val model = ExoPlayerModel(app)
    val settings = PreferencesPlayerSettings(app)
    val library = LibraryController(
        MediaStoreVideoLibrary(app),
        viewModelScope,
        PreferencesPinnedFolderStore(app),
        PreferencesFavoriteStore(app),
        PreferencesSortStore(app),
    ) { name -> folderLabel(app, name) }
    val controller = PlayerController(model, viewModelScope, settings, playlist = { library.playlistAround(model.videoId) })
        .also {
            library.onVideosTrashed = it::onVideosRemoved
            library.onVideoChosen = it::onLibraryVideoChosen
        }

    init {
        saved.get<Bundle>(SAVED_PLAYER)?.let { state ->
            state.getString(SAVED_VIDEO)?.let { video ->
                controller.onVideoPicked(video.toUri())
                model.seekTo(state.getLong(SAVED_POSITION))
            }
        }
        // Read when Android saves the state, so the position is the one at that moment.
        saved.setSavedStateProvider(SAVED_PLAYER) {
            model.refreshProgress()
            bundleOf(SAVED_VIDEO to model.videoUri?.toString(), SAVED_POSITION to model.positionMs)
        }
    }

    /** The activity is gone for good: the player gives its decoders back. The scope is cancelled by the ViewModel itself. */
    override fun onCleared() {
        model.release()
    }
}

private const val SAVED_PLAYER = "player"
private const val SAVED_VIDEO = "video"
private const val SAVED_POSITION = "position"

/** The name of a folder to show people: the two names that are no real folders are translated, other folders show as they are called. */
private fun folderLabel(context: Context, name: String): String = when (name) {
    FAVORITES_FOLDER -> context.getString(R.string.folder_favorites)
    "" -> context.getString(R.string.folder_other)
    else -> name
}
