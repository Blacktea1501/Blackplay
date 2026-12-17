package dev.blacktea.videoplayer.view

import android.net.Uri
import android.widget.Toast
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import dev.blacktea.videoplayer.R
import dev.blacktea.videoplayer.controller.PlayerController
import dev.blacktea.videoplayer.model.PlayerModel
import dev.blacktea.videoplayer.view.components.HoldSpeedLabel
import dev.blacktea.videoplayer.view.components.OpenButton
import dev.blacktea.videoplayer.view.components.OpenVideoPrompt
import dev.blacktea.videoplayer.view.components.PlayerControls
import dev.blacktea.videoplayer.view.components.VideoSurface

/** The player screen. It draws the model's state and forwards every action to the controller. */
@Composable
fun PlayerScreen(
    model: PlayerModel,
    controller: PlayerController,
    externalVideoUri: Uri? = null,
    modifier: Modifier = Modifier,
) {
    // Saved across activity recreation, so the same video is reopened afterwards.
    var pickedUri by rememberSaveable { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) pickedUri = uri.toString()
    }
    val openPicker = { picker.launch(arrayOf("video/*")) }
    // A video opened from another app. A plain file path needs the storage permission first;
    // content links already come with access, so they play right away.
    val context = LocalContext.current
    var uriWaitingForPermission by remember { mutableStateOf<Uri?>(null) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val uri = uriWaitingForPermission
        uriWaitingForPermission = null
        if (granted && uri != null) {
            pickedUri = uri.toString()
        } else {
            Toast.makeText(context, R.string.storage_permission_needed, Toast.LENGTH_LONG).show()
        }
    }
    LaunchedEffect(externalVideoUri) {
        val uri = externalVideoUri ?: return@LaunchedEffect
        if (uri.scheme == "file" && !context.hasVideoReadPermission()) {
            uriWaitingForPermission = uri
            permissionLauncher.launch(VideoReadPermission)
        } else {
            pickedUri = uri.toString()
        }
    }
    LaunchedEffect(pickedUri) { pickedUri?.let { controller.onVideoPicked(it.toUri()) } }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        if (model.videoUri == null) {
            OpenVideoPrompt(onClick = openPicker, modifier = Modifier.align(Alignment.Center))
        } else {
            VideoSurface(
                player = model.videoPlayer,
                onTap = controller::onSurfaceTapped,
                onHoldStart = controller::onHoldStarted,
                onHoldDrag = controller::onHoldDragged,
                onHoldEnd = controller::onHoldEnded,
            )
            controller.holdSpeed?.let { speed ->
                HoldSpeedLabel(
                    speed = speed,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 16.dp),
                )
            }
            if (controller.controlsVisible) {
                OpenButton(
                    onClick = openPicker,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .displayCutoutPadding()
                        .padding(12.dp),
                )
                val previewBitmap = controller.previewFrame
                val previewImage = remember(previewBitmap) { previewBitmap?.asImageBitmap() }
                PlayerControls(
                    positionMs = controller.displayedPositionMs,
                    durationMs = model.durationMs,
                    isPlaying = model.isPlaying,
                    hasEnded = model.hasEnded,
                    scrubbing = controller.scrubbing,
                    previewFrame = previewImage,
                    looping = model.isLooping,
                    playbackSpeed = model.playbackSpeed,
                    availableSpeeds = PlayerModel.AVAILABLE_SPEEDS,
                    speedMenuVisible = controller.speedMenuVisible,
                    onLoopClick = controller::onLoopClicked,
                    onSpeedButtonClick = controller::onSpeedButtonClicked,
                    onSpeedSelected = controller::onSpeedSelected,
                    onSpeedMenuDismiss = controller::onSpeedMenuDismissed,
                    onStepClick = controller::onStepClicked,
                    onPlayPauseClick = controller::onPlayPauseClicked,
                    onScrubStart = controller::onScrubStarted,
                    onScrub = controller::onScrubChanged,
                    onScrubEnd = controller::onScrubFinished,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
