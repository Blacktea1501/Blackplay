package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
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
        // A rounded dark panel with a hairline border, floating a little below the button.
        DropdownMenu(
            expanded = menuVisible,
            onDismissRequest = onMenuDismiss,
            shape = RoundedCornerShape(20.dp),
            containerColor = Color(0xE61C1C1E),
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
            offset = DpOffset(0.dp, 8.dp),
            modifier = Modifier.defaultMinSize(minWidth = 148.dp),
        ) {
            availableSpeeds.forEach { option ->
                val selected = option == speed
                DropdownMenuItem(
                    text = {
                        Text(
                            formatSpeed(option),
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        )
                    },
                    onClick = { onSpeedSelected(option) },
                    // The current speed has a soft highlight and a tick, so it reads at a glance.
                    trailingIcon = { if (selected) Icon(Icons.Filled.Check, contentDescription = "Current speed", tint = Color.White) },
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 1.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) Color.White.copy(alpha = 0.14f) else Color.Transparent),
                )
            }
        }
    }
}
