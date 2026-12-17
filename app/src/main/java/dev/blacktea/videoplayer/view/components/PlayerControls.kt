package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.dp

/** The bottom bar: seek bar on top, frame-step and play/pause buttons below. Holds no state. */
@Composable
fun PlayerControls(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    hasEnded: Boolean,
    scrubbing: Boolean,
    previewFrame: ImageBitmap?,
    looping: Boolean,
    playbackSpeed: Float,
    availableSpeeds: List<Float>,
    speedMenuVisible: Boolean,
    onLoopClick: () -> Unit,
    onSpeedButtonClick: () -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onSpeedMenuDismiss: () -> Unit,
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
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 12.dp),
    ) {
        SeekBar(
            positionMs = positionMs,
            durationMs = durationMs,
            scrubbing = scrubbing,
            previewFrame = previewFrame,
            onScrubStart = onScrubStart,
            onScrub = onScrub,
            onScrubEnd = onScrubEnd,
        )
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.align(Alignment.Center),
            ) {
                StepButton(forward = false, onClick = { onStepClick(false) })
                PlayPauseButton(isPlaying = isPlaying, hasEnded = hasEnded, onClick = onPlayPauseClick)
                StepButton(forward = true, onClick = { onStepClick(true) })
            }
            LoopButton(
                looping = looping,
                onClick = onLoopClick,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            SpeedControl(
                speed = playbackSpeed,
                availableSpeeds = availableSpeeds,
                menuVisible = speedMenuVisible,
                onButtonClick = onSpeedButtonClick,
                onSpeedSelected = onSpeedSelected,
                onMenuDismiss = onSpeedMenuDismiss,
                modifier = Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}
