package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.util.formatTime
import dev.blacktea.videoplayer.view.theme.OverlayColor
import kotlin.math.abs

/** The position a swipe seeks to, with how far it moved from where it began, e.g. `1:05:12 (+0:30)`. */
@Composable
fun SwipeSeekLabel(positionMs: Long, deltaMs: Long, modifier: Modifier = Modifier) {
    val sign = if (deltaMs < 0) "-" else "+"
    Text(
        text = "${formatTime(positionMs)} ($sign${formatTime(abs(deltaMs))})",
        color = Color.White,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier
            .background(OverlayColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}
