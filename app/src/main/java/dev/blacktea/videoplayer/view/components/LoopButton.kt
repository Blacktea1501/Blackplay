package dev.blacktea.videoplayer.view.components

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.blacktea.videoplayer.view.theme.OverlayColor

/** Toggle for repeating the video. Filled white while looping is on. Holds no state. */
@Composable
fun LoopButton(looping: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onClick,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = if (looping) Color.White else OverlayColor,
            contentColor = if (looping) Color.Black else Color.White,
        ),
        modifier = modifier,
    ) { Text("Loop") }
}
