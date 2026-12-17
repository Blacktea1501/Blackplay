package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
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
        DropdownMenu(
            expanded = menuVisible,
            onDismissRequest = onMenuDismiss,
            containerColor = Color(0xFF202020),
        ) {
            availableSpeeds.forEach { option ->
                DropdownMenuItem(
                    text = { Text(formatSpeed(option), color = Color.White) },
                    onClick = { onSpeedSelected(option) },
                    // The selected speed is shown as a bold dot before the label.
                    leadingIcon = {
                        if (option == speed) Text("•", color = Color.White)
                    },
                )
            }
        }
    }
}
