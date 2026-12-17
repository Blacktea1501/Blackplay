package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.util.formatSpeed
import dev.blacktea.videoplayer.view.theme.OverlayColor

/** Small speed label, shown while the screen is held. */
@Composable
fun HoldSpeedLabel(speed: Float, modifier: Modifier = Modifier) {
    Text(
        text = "${formatSpeed(speed)} \u25B8\u25B8",
        color = Color.White,
        style = MaterialTheme.typography.titleSmall,
        modifier = modifier
            .background(OverlayColor, CircleShape)
            .padding(horizontal = 14.dp, vertical = 6.dp),
    )
}
