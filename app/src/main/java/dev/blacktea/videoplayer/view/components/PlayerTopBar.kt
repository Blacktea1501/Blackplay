package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp

/** The top bar: loop, speed, share, open another file, and the settings button. Holds no state. */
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
        ShareButton(onClick = onShareClick)
        OpenButton(onClick = onOpenClick)
        SettingsButton(onClick = onSettingsClick)
    }
}
