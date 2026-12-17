package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The top bar: loop, speed, open another file, and the settings button. Holds no state. */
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
        OpenButton(onClick = onOpenClick)
        SettingsButton(onClick = onSettingsClick)
    }
}
