package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp

/** The top bar: loop, speed, audio and subtitles, share, open another file, and the settings button. Holds no state. */
@Composable
fun PlayerTopBar(
    looping: Boolean,
    playbackSpeed: Float,
    availableSpeeds: List<Float>,
    speedMenuVisible: Boolean,
    onLoopClick: () -> Unit,
    onSpeedButtonClick: () -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onSpeedMenuDismiss: () -> Unit,
    tracksMenuVisible: Boolean,
    audioTracks: List<TrackItem>,
    subtitleTracks: List<TrackItem>,
    subtitlesOff: Boolean,
    onTracksButtonClick: () -> Unit,
    onAudioSelected: (String) -> Unit,
    onSubtitleSelected: (String?) -> Unit,
    onLoadSubtitleFileClick: () -> Unit,
    onTracksMenuDismiss: () -> Unit,
    onShareClick: () -> Unit,
    onOpenClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        LoopButton(looping = looping, onClick = onLoopClick)
        SpeedControl(
            speed = playbackSpeed,
            availableSpeeds = availableSpeeds,
            menuVisible = speedMenuVisible,
            onButtonClick = onSpeedButtonClick,
            onSpeedSelected = onSpeedSelected,
            onMenuDismiss = onSpeedMenuDismiss,
        )
        TracksControl(
            menuVisible = tracksMenuVisible,
            audioTracks = audioTracks,
            subtitleTracks = subtitleTracks,
            subtitlesOff = subtitlesOff,
            onButtonClick = onTracksButtonClick,
            onAudioSelected = onAudioSelected,
            onSubtitleSelected = onSubtitleSelected,
            onLoadFileClick = onLoadSubtitleFileClick,
            onMenuDismiss = onTracksMenuDismiss,
        )
        ShareButton(onClick = onShareClick)
        OpenButton(onClick = onOpenClick)
        SettingsButton(onClick = onSettingsClick)
    }
}
