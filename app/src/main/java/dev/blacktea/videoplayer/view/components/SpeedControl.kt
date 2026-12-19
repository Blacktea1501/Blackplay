package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.blacktea.videoplayer.util.formatSpeed
import dev.blacktea.videoplayer.view.theme.OverlayColor

/** Button showing the current speed, with a menu to pick another one. Holds no state. */
@Composable
fun SpeedControl(
    speed: Float,
    availableSpeeds: List<Float>,
    menuVisible: Boolean,
    onButtonClick: () -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onMenuDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        FilledTonalButton(
            onClick = onButtonClick,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = OverlayColor,
                contentColor = Color.White,
            ),
        ) { Text(formatSpeed(speed)) }
        StyledMenu(expanded = menuVisible, onDismiss = onMenuDismiss) {
            availableSpeeds.forEach { option ->
                StyledMenuItem(text = formatSpeed(option), selected = option == speed, onClick = { onSpeedSelected(option) })
            }
        }
    }
}
