package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.view.theme.OverlayColor

@Composable
fun StepButton(forward: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledIconButton(
        onClick = onClick,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = OverlayColor,
            contentColor = Color.White,
        ),
        modifier = modifier.size(52.dp),
    ) {
        Icon(
            imageVector = if (forward) {
                Icons.AutoMirrored.Filled.KeyboardArrowRight
            } else {
                Icons.AutoMirrored.Filled.KeyboardArrowLeft
            },
            contentDescription = if (forward) "Next frame" else "Previous frame",
            modifier = Modifier.size(32.dp),
        )
    }
}

@Composable
fun PlayPauseButton(
    isPlaying: Boolean,
    hasEnded: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledIconButton(
        onClick = onClick,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = Color.White,
            contentColor = Color.Black,
        ),
        modifier = modifier.size(64.dp),
    ) {
        if (isPlaying) {
            // The core icon set has no pause icon, so draw one.
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(2) {
                    Box(
                        Modifier
                            .width(7.dp)
                            .height(24.dp)
                            .background(Color.Black, RoundedCornerShape(2.dp)),
                    )
                }
            }
        } else if (hasEnded) {
            Icon(Icons.Filled.Refresh, contentDescription = "Replay", modifier = Modifier.size(36.dp))
        } else {
            Icon(Icons.Filled.PlayArrow, contentDescription = "Play", modifier = Modifier.size(40.dp))
        }
    }
}

/** Circular button that skips by a set number of seconds, labelled with that number. */
@Composable
fun SkipButton(forward: Boolean, seconds: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledIconButton(
        onClick = onClick,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = OverlayColor,
            contentColor = Color.White,
        ),
        modifier = modifier.size(48.dp),
    ) {
        Text(
            text = "${if (forward) "+" else "\u2212"}$seconds",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
        // Spoken label for screen readers.
        Box(Modifier.semantics { contentDescription = "Skip ${if (forward) "forward" else "back"} $seconds seconds" })
    }
}
