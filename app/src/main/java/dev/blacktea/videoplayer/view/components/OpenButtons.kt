package dev.blacktea.videoplayer.view.components

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import dev.blacktea.videoplayer.view.theme.OverlayColor

/** Small button shown over the video, to switch to another file. */
@Composable
fun OpenButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onClick,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = OverlayColor,
            contentColor = Color.White,
        ),
        modifier = modifier,
    ) { Text("Open") }
}

/** Large button shown on the empty start screen. */
@Composable
fun OpenVideoPrompt(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalButton(
        onClick = onClick,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = Color.White,
            contentColor = Color.Black,
        ),
        modifier = modifier,
    ) { Text("Open video") }
}
