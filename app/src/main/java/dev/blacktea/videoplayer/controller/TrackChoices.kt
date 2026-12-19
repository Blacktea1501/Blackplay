package dev.blacktea.videoplayer.controller

import android.net.Uri
import androidx.compose.runtime.*
import dev.blacktea.videoplayer.model.PlayerModel
import dev.blacktea.videoplayer.model.TrackOption

/**
 * The audio and subtitle menu: which choices it lists, picking a track, and loading a subtitle file.
 * Reached as `controller.tracks`.
 */
class TrackChoices internal constructor(
    private val model: PlayerModel,
    private val interacted: () -> Unit,
) {
    /** True while the menu is open. */
    var menuVisible by mutableStateOf(false)
        private set

    /** True after "Load subtitle file", until the view has opened the file picker and called [onPickerLaunched]. */
    var pickerRequested by mutableStateOf(false)
        private set

    /** True when the chosen file was not a subtitle file. The view shows a message, then calls [onFileRejectionShown]. */
    var fileRejected by mutableStateOf(false)
        private set

    /** True while the video is paused because the picker covers the screen, so it can carry on afterwards. */
    private var pausedForPicker = false

    /** The audio tracks to list. A single track is no choice, so then the menu has no audio section. */
    val audioChoices: List<TrackOption>
        get() = model.audioTracks.takeIf { it.size > 1 }.orEmpty()

    val subtitleChoices: List<TrackOption> get() = model.subtitleTracks

    /** True while no subtitle is shown, which ticks the "Off" entry. */
    val subtitlesOff: Boolean get() = model.subtitlesOff

    fun onButtonClicked() {
        interacted()
        menuVisible = !menuVisible
    }

    fun onMenuDismissed() {
        interacted()
        menuVisible = false
    }

    fun onAudioSelected(id: String) {
        interacted()
        model.selectAudioTrack(id)
        menuVisible = false
    }

    /** A subtitle track was picked, or null for "Off". */
    fun onSubtitleSelected(id: String?) {
        interacted()
        model.selectSubtitleTrack(id)
        menuVisible = false
    }

    /** "Load subtitle file": the video pauses, because the file picker takes over the screen. */
    fun onLoadFileClicked() {
        interacted()
        menuVisible = false
        pausedForPicker = model.isPlaying
        model.pause()
        pickerRequested = true
    }

    fun onPickerLaunched() {
        pickerRequested = false
    }

    /** The picker closed: with the chosen file, or with null when the user backed out. The video carries on if it was playing. */
    fun onFilePicked(uri: Uri?) {
        interacted()
        if (uri != null && !model.addSubtitleFile(uri)) fileRejected = true
        if (pausedForPicker) model.play()
        pausedForPicker = false
    }

    fun onFileRejectionShown() {
        fileRejected = false
    }

    /** Closes the menu without a choice, for when the video closes or the app shrinks to a floating window. */
    internal fun close() {
        menuVisible = false
    }
}
