package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Three-dot button that opens the settings menu. Holds no state. */
@Composable
fun SettingsMenu(
    skipSeconds: Int,
    skipOptions: List<Int>,
    menuVisible: Boolean,
    onButtonClick: () -> Unit,
    onSkipSecondsSelected: (Int) -> Unit,
    onMenuDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        IconButton(
            onClick = onButtonClick,
            colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
        ) {
            Icon(Icons.Filled.MoreVert, contentDescription = "Settings")
        }
        DropdownMenu(
            expanded = menuVisible,
            onDismissRequest = onMenuDismiss,
            containerColor = Color(0xFF202020),
        ) {
            Text(
                text = "Skip interval",
                color = Color.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
            skipOptions.forEach { option ->
                DropdownMenuItem(
                    text = { Text("$option seconds", color = Color.White) },
                    onClick = { onSkipSecondsSelected(option) },
                    // The selected option is shown as a dot before the label.
                    leadingIcon = { if (option == skipSeconds) Text("•", color = Color.White) },
                )
            }
        }
    }
}
