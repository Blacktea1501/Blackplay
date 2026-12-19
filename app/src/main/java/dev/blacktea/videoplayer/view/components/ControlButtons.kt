package dev.blacktea.videoplayer.view.components

import dev.blacktea.videoplayer.R
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.withTransform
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
        modifier = modifier.size(44.dp),
    ) {
        Icon(
            imageVector = if (forward) {
                Icons.AutoMirrored.Filled.KeyboardArrowRight
            } else {
                Icons.AutoMirrored.Filled.KeyboardArrowLeft
            },
            contentDescription = stringResource(if (forward) R.string.next_frame else R.string.previous_frame),
            modifier = Modifier.size(28.dp),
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
        modifier = modifier.size(60.dp),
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
            Icon(Icons.Filled.Refresh, contentDescription = stringResource(R.string.replay), modifier = Modifier.size(36.dp))
        } else {
            Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.play), modifier = Modifier.size(40.dp))
        }
    }
}

/** Circular button for the next or previous video: a triangle with a bar, like the usual media buttons. */
@Composable
fun NeighbourVideoButton(forward: Boolean, enabled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(if (forward) R.string.next_video else R.string.previous_video)
    FilledIconButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = OverlayColor,
            contentColor = Color.White,
            disabledContainerColor = OverlayColor,
            disabledContentColor = Color.White.copy(alpha = 0.35f),
        ),
        modifier = modifier.size(40.dp),
    ) {
        val color = LocalContentColor.current
        // The core icon set has no skip icon, so draw one. It points right, and is mirrored for "previous".
        Canvas(
            Modifier
                .size(16.dp)
                .semantics { contentDescription = description },
        ) {
            withTransform({ if (!forward) scale(-1f, 1f, pivot = center) }) {
                val bar = size.width * 0.18f
                val tip = size.width - bar * 1.6f
                val triangle = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(tip, size.height / 2)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(triangle, color)
                drawRect(color, topLeft = Offset(size.width - bar, 0f), size = Size(bar, size.height))
            }
        }
    }
}

/** Circular button that skips by a set number of seconds, labelled with that number. */
@Composable
fun SkipButton(forward: Boolean, seconds: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val description = stringResource(
        if (forward) R.string.skip_forward else R.string.skip_back,
        pluralStringResource(R.plurals.seconds_count, seconds, seconds),
    )
    FilledIconButton(
        onClick = onClick,
        shape = CircleShape,
        colors = IconButtonDefaults.filledIconButtonColors(
            containerColor = OverlayColor,
            contentColor = Color.White,
        ),
        modifier = modifier.size(44.dp),
    ) {
        Text(
            text = "${if (forward) "+" else "\u2212"}$seconds",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
        )
        // Spoken label for screen readers.
        Box(Modifier.semantics { contentDescription = description })
    }
}
