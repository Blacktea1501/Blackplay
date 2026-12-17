package dev.blacktea.videoplayer.player.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.player.PlayerController
import dev.blacktea.videoplayer.player.preview.FramePreviewLoader
import kotlinx.coroutines.flow.collectLatest

/** The bottom bar: seek bar on top, frame-step and play/pause buttons below. */
@Composable
fun PlayerControls(controller: PlayerController, videoUri: Uri, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val previewLoader = remember(videoUri) { FramePreviewLoader(context, videoUri) }
    DisposableEffect(previewLoader) { onDispose { previewLoader.close() } }

    var scrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var previewFrame by remember { mutableStateOf<ImageBitmap?>(null) }

    // Load a preview for the latest drag position. A newer position cancels an older request.
    LaunchedEffect(scrubbing) {
        previewFrame = null
        if (!scrubbing) return@LaunchedEffect
        snapshotFlow { scrubFraction }.collectLatest { fraction ->
            val frame = previewLoader.frameAt((fraction * controller.durationMs).toLong())
            if (frame != null) previewFrame = frame.asImageBitmap()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))))
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(start = 16.dp, end = 16.dp, top = 32.dp, bottom = 12.dp),
    ) {
        SeekBar(
            positionMs = if (scrubbing) (scrubFraction * controller.durationMs).toLong() else controller.positionMs,
            durationMs = controller.durationMs,
            scrubbing = scrubbing,
            previewFrame = previewFrame,
            onScrubStart = { scrubbing = true },
            onScrub = { scrubFraction = it },
            onScrubEnd = {
                // The video only seeks on release; during the drag the preview shows the target.
                controller.seekTo((scrubFraction * controller.durationMs).toLong())
                scrubbing = false
            },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton(forward = false, onClick = { controller.stepFrame(forward = false) })
            PlayPauseButton(isPlaying = controller.isPlaying, onClick = controller::togglePlayPause)
            StepButton(forward = true, onClick = { controller.stepFrame(forward = true) })
        }
    }
}
