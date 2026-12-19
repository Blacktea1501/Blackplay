package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.view.theme.*

/** The bottom bar: seek bar on top, previous/next video, skip, frame-step and play/pause buttons below. Holds no state. */
@Composable
fun PlayerControls(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    hasEnded: Boolean,
    skipSeconds: Int,
    hasNext: Boolean,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    onSkipClick: (forward: Boolean) -> Unit,
    onStepClick: (forward: Boolean) -> Unit,
    onPlayPauseClick: () -> Unit,
    onScrubStart: () -> Unit,
    onScrub: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, ControlsShadeColor)))
            .windowInsetsPadding(WindowInsets.navigationBarsIgnoringVisibility)
            .displayCutoutPadding()
            .padding(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 12.dp),
    ) {
        SeekBar(
            positionMs = positionMs,
            durationMs = durationMs,
            onScrubStart = onScrubStart,
            onScrub = onScrub,
            onScrubEnd = onScrubEnd,
        )
        // Seven buttons: spread over the width on a narrow screen, but kept together on a wide one.
        Row(
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth().align(Alignment.CenterHorizontally),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeighbourVideoButton(forward = false, enabled = true, onClick = onPreviousClick)
            SkipButton(forward = false, seconds = skipSeconds, onClick = { onSkipClick(false) })
            StepButton(forward = false, onClick = { onStepClick(false) })
            PlayPauseButton(isPlaying = isPlaying, hasEnded = hasEnded, onClick = onPlayPauseClick)
            StepButton(forward = true, onClick = { onStepClick(true) })
            SkipButton(forward = true, seconds = skipSeconds, onClick = { onSkipClick(true) })
            NeighbourVideoButton(forward = true, enabled = hasNext, onClick = onNextClick)
        }
    }
}
