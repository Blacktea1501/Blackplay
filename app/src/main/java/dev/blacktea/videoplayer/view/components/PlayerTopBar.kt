package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** The top bar: loop, speed, open another file, and the settings menu. Holds no state. */
@Composable
fun PlayerTopBar(
    looping: Boolean,
    playbackSpeed: Float,
    availableSpeeds: List<Float>,
    speedMenuVisible: Boolean,
    skipSeconds: Int,
    skipOptions: List<Int>,
    settingsMenuVisible: Boolean,
    onLoopClick: () -> Unit,
    onSpeedButtonClick: () -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onSpeedMenuDismiss: () -> Unit,
    onOpenClick: () -> Unit,
    onSettingsButtonClick: () -> Unit,
    onSkipSecondsSelected: (Int) -> Unit,
    onSettingsMenuDismiss: () -> Unit,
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
        SettingsMenu(
            skipSeconds = skipSeconds,
            skipOptions = skipOptions,
            menuVisible = settingsMenuVisible,
            onButtonClick = onSettingsButtonClick,
            onSkipSecondsSelected = onSkipSecondsSelected,
            onMenuDismiss = onSettingsMenuDismiss,
        )
    }
}
