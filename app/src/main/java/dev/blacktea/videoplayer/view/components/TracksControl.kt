package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.R

/** One entry of the track menu: the [title] is null when the file names the track in no way, and the menu numbers it. */
data class TrackItem(val id: String, val title: String?, val selected: Boolean)

/**
 * Button for the audio and subtitle menu. The menu lists the audio tracks (only when there is a choice),
 * the subtitle tracks with an "Off" entry, and a way to load a subtitle file. Holds no state.
 */
@Composable
fun TracksControl(
    menuVisible: Boolean,
    audioTracks: List<TrackItem>,
    subtitleTracks: List<TrackItem>,
    subtitlesOff: Boolean,
    onButtonClick: () -> Unit,
    onAudioSelected: (String) -> Unit,
    onSubtitleSelected: (String?) -> Unit,
    onLoadFileClick: () -> Unit,
    onMenuDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        IconButton(
            onClick = onButtonClick,
            colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
        ) {
            Icon(painterResource(R.drawable.ic_subtitles), contentDescription = stringResource(R.string.audio_and_subtitles))
        }
        StyledMenu(expanded = menuVisible, onDismiss = onMenuDismiss) {
            if (audioTracks.isNotEmpty()) {
                MenuHeader(stringResource(R.string.audio))
                audioTracks.forEachIndexed { index, track ->
                    StyledMenuItem(
                        text = track.title ?: stringResource(R.string.track_number, index + 1),
                        selected = track.selected,
                        onClick = { onAudioSelected(track.id) },
                    )
                }
            }
            MenuHeader(stringResource(R.string.subtitles))
            StyledMenuItem(text = stringResource(R.string.subtitles_off), selected = subtitlesOff, onClick = { onSubtitleSelected(null) })
            subtitleTracks.forEachIndexed { index, track ->
                StyledMenuItem(
                    text = track.title ?: stringResource(R.string.track_number, index + 1),
                    selected = track.selected,
                    onClick = { onSubtitleSelected(track.id) },
                )
            }
            StyledMenuItem(text = stringResource(R.string.load_subtitle_file), selected = false, onClick = onLoadFileClick)
        }
    }
}

/** A small heading that splits the menu into sections. */
@Composable
private fun MenuHeader(text: String) {
    Text(
        text = text,
        color = Color.White.copy(alpha = 0.6f),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
    )
}
