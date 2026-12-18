package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.dp

/** The bottom bar: seek bar on top, skip, frame-step and play/pause buttons below. Holds no state. */
@Composable
fun PlayerControls(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    hasEnded: Boolean,
    skipSeconds: Int,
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
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))))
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkipButton(forward = false, seconds = skipSeconds, onClick = { onSkipClick(false) })
            StepButton(forward = false, onClick = { onStepClick(false) })
            PlayPauseButton(isPlaying = isPlaying, hasEnded = hasEnded, onClick = onPlayPauseClick)
            StepButton(forward = true, onClick = { onStepClick(true) })
            SkipButton(forward = true, seconds = skipSeconds, onClick = { onSkipClick(true) })
        }
    }
}
