package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.view.theme.OverlayColor

/** Brief label at the side of the screen after a double tap skipped through the video, such as "10 s ▸▸". */
@Composable
fun SkipFlashLabel(forward: Boolean, seconds: Int, modifier: Modifier = Modifier) {
    Text(
        text = if (forward) "$seconds s \u25B8\u25B8" else "\u25C2\u25C2 $seconds s",
        color = Color.White,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier
            .background(OverlayColor, CircleShape)
            .padding(horizontal = 18.dp, vertical = 10.dp),
    )
}
