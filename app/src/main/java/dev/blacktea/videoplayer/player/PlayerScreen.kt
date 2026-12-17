package dev.blacktea.videoplayer.player

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dev.blacktea.videoplayer.player.ui.OpenButton
import dev.blacktea.videoplayer.player.ui.OpenVideoPrompt
import dev.blacktea.videoplayer.player.ui.PlayerControls
import dev.blacktea.videoplayer.player.ui.VideoSurface
import kotlinx.coroutines.delay

private const val PROGRESS_POLL_MS = 100L

/** The player screen: picks the file, shows the video and the controls over it. */
@Composable
fun PlayerScreen(modifier: Modifier = Modifier) {
    val controller = rememberPlayerController()

    // Saved across activity recreation, so the same video is reopened afterwards.
    var pickedUri by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pickedUri = uri.toString()
    }
    val openPicker = { picker.launch(arrayOf("video/*")) }
    LaunchedEffect(pickedUri) { pickedUri?.let { controller.open(it.toUri()) } }

    var controlsVisible by remember { mutableStateOf(true) }
    LaunchedEffect(controlsVisible, controller.videoUri) {
        while (controlsVisible) {
            controller.updateProgress()
            delay(PROGRESS_POLL_MS)
        }
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        val videoUri = controller.videoUri
        if (videoUri == null) {
            OpenVideoPrompt(onClick = openPicker, modifier = Modifier.align(Alignment.Center))
        } else {
            VideoSurface(player = controller.player, onTap = { controlsVisible = !controlsVisible })
            if (controlsVisible) {
                OpenButton(
                    onClick = openPicker,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(12.dp),
                )
                PlayerControls(
                    controller = controller,
                    videoUri = videoUri,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
