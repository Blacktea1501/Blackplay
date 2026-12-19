package dev.blacktea.videoplayer.view

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.view.*
import androidx.media3.common.Player
import dev.blacktea.videoplayer.R
import dev.blacktea.videoplayer.controller.*
import dev.blacktea.videoplayer.model.PlayerModel
import dev.blacktea.videoplayer.model.TrackOption
import dev.blacktea.videoplayer.util.trackTitle
import dev.blacktea.videoplayer.view.components.*

/** How long the controls take to fade in and out. Out is slower, so it reads as a gentle fade. */
private const val CONTROLS_FADE_IN_MS = 200
private const val CONTROLS_FADE_OUT_MS = 800

/** The player screen. It draws the model's state and forwards every action to the controller. */
@Composable
fun PlayerScreen(
    model: PlayerModel,
    player: Player,
    controller: PlayerController,
    library: LibraryController,
    accessCheckCount: Int,
    modifier: Modifier = Modifier,
    externalVideoUri: Uri? = null,
    onExternalVideoOpened: () -> Unit = {},
) {
    // Saved across activity recreation, so the same video is reopened afterwards.
    var pickedUri by rememberSaveable { mutableStateOf<String?>(null) }
    // Choosing the video that is already open only closes the library, so it carries on where it was.
    val openVideo = { uri: Uri -> if (uri.toString() == pickedUri) controller.onLibraryClosed() else pickedUri = uri.toString() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) openVideo(uri)
    }
    // Platform glue only: the controller decides when the picker opens.
    LaunchedEffect(controller.pickerRequested) {
        if (controller.pickerRequested) {
            picker.launch(arrayOf("video/*"))
            controller.onPickerLaunched()
        }
    }
    // Platform glue only: the controller decides when the subtitle file picker opens and what the chosen file means.
    val tracks = controller.tracks
    val subtitlePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> tracks.onFilePicked(uri) }
    LaunchedEffect(tracks.pickerRequested) {
        if (tracks.pickerRequested) {
            // Subtitle files have no reliable MIME type, so the picker lists everything.
            subtitlePicker.launch(arrayOf("*/*"))
            tracks.onPickerLaunched()
        }
    }
    // Back from a video shows the library; back from the library over a video returns to the video.
    // The settings page handles its own back.
    BackHandler(enabled = model.hasVideo && !controller.libraryVisible, onBack = controller::onBackPressed)
    BackHandler(enabled = model.hasVideo && controller.libraryRequested, onBack = controller::onLibraryClosed)
    // Platform glue only: the controller decides when the permission is needed and what follows.
    val context = LocalContext.current
    // Platform glue only: the controller decides when the video is shared and which one.
    LaunchedEffect(controller.shareRequested) {
        val uri = controller.shareUri
        if (uri != null) context.shareVideos(listOf(uri))
        if (controller.shareRequested) controller.onShareLaunched()
    }
    // Platform glue only: the controller decides what the permission means for the library.
    LaunchedEffect(accessCheckCount) { library.onAccessChecked(context.hasVideoReadPermission()) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        controller.onPermissionResult(granted)
    }
    LaunchedEffect(controller.permissionRequested) {
        if (controller.permissionRequested) permissionLauncher.launch(VideoReadPermission)
    }
    LaunchedEffect(tracks.fileRejected) {
        if (tracks.fileRejected) {
            Toast.makeText(context, R.string.subtitle_file_not_supported, Toast.LENGTH_LONG).show()
            tracks.onFileRejectionShown()
        }
    }
    LaunchedEffect(controller.permissionDenied) {
        if (controller.permissionDenied) {
            Toast.makeText(context, R.string.storage_permission_needed, Toast.LENGTH_LONG).show()
            controller.onPermissionMessageShown()
            // The request is over, so a later request for the same video is a new one.
            onExternalVideoOpened()
        }
    }
    // Also keep videos opened some other way (e.g. from another app), so they survive recreation too.
    var hadVideo by remember { mutableStateOf(false) }
    LaunchedEffect(model.videoUri) {
        val uri = model.videoUri
        if (uri != null) {
            pickedUri = uri.toString()
            hadVideo = true
        } else if (hadVideo) {
            // The video was closed: forget it, so picking the same file again opens it again.
            pickedUri = null
            hadVideo = false
        }
    }
    LaunchedEffect(pickedUri) { pickedUri?.let { controller.onVideoPicked(it.toUri()) } }
    LaunchedEffect(Unit) { controller.onAppStarted(context.hasVideoReadPermission()) }
    // Applied after the restored video, so a video requested by another app wins.
    LaunchedEffect(externalVideoUri) {
        externalVideoUri?.let { controller.onExternalVideoReceived(it, context.hasVideoReadPermission()) }
    }
    // Once the video from the other app is open, tell the activity to drop the request.
    LaunchedEffect(model.videoUri, externalVideoUri) {
        if (externalVideoUri != null && model.videoUri == externalVideoUri) onExternalVideoOpened()
    }

    // Platform glue only: the controller decides when the bars are hidden.
    val view = LocalView.current
    LaunchedEffect(controller.systemBarsHidden) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val bars = WindowCompat.getInsetsController(window, view)
        bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (controller.systemBarsHidden) bars.hide(WindowInsetsCompat.Type.systemBars()) else bars.show(WindowInsetsCompat.Type.systemBars())
    }

    PictureInPictureEffect(controller)

    DisposableEffect(controller.keepScreenOn) {
        val window = (view.context as? Activity)?.window
        if (controller.keepScreenOn) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        if (model.videoUri != null) {
            VideoSurface(
                player = player,
                onTap = controller::onPictureTapped,
                canStartHold = controller::canStartHold,
                onHoldStart = controller::onHoldStarted,
                onHoldDrag = controller::onHoldDragged,
                onHoldEnd = controller::onHoldEnded,
                canStartSeek = controller::canStartSwipeSeek,
                seekVerdict = controller::swipeVerdict,
                onSeekStart = controller::onSwipeSeekStarted,
                onSeekDrag = controller::onSwipeSeekDragged,
                onSeekEnd = controller::onSwipeSeekEnded,
                zoom = controller.zoom,
                panX = controller.panX,
                panY = controller.panY,
                onZoomGesture = controller::onZoomGesture,
            )
            controller.skipFlash?.let { flash ->
                SkipFlashLabel(
                    forward = flash.forward,
                    seconds = flash.seconds,
                    modifier = Modifier
                        .align(if (flash.forward) Alignment.CenterEnd else Alignment.CenterStart)
                        .displayCutoutPadding()
                        .padding(horizontal = 48.dp),
                )
            }
            controller.swipeSeekDeltaMs?.let { delta ->
                SwipeSeekLabel(
                    positionMs = controller.displayedPositionMs,
                    deltaMs = delta,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            controller.holdSpeed?.let { speed ->
                HoldSpeedLabel(
                    speed = speed,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                        .padding(top = 72.dp), // below the top bar
                )
            }
            AnimatedVisibility(
                visible = controller.controlsVisible,
                enter = if (model.fadeControls) fadeIn(tween(CONTROLS_FADE_IN_MS)) else EnterTransition.None,
                exit = if (model.fadeControls) fadeOut(tween(CONTROLS_FADE_OUT_MS)) else ExitTransition.None,
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    PlayerTopBar(
                        looping = model.isLooping,
                        playbackSpeed = model.playbackSpeed,
                        availableSpeeds = PlayerModel.AVAILABLE_SPEEDS,
                        speedMenuVisible = controller.speedMenuVisible,
                        onLoopClick = controller::onLoopClicked,
                        onSpeedButtonClick = controller::onSpeedButtonClicked,
                        onSpeedSelected = controller::onSpeedSelected,
                        onSpeedMenuDismiss = controller::onSpeedMenuDismissed,
                        tracksMenuVisible = tracks.menuVisible,
                        audioTracks = tracks.audioChoices.map { it.toItem() },
                        subtitleTracks = tracks.subtitleChoices.map { it.toItem() },
                        subtitlesOff = tracks.subtitlesOff,
                        onTracksButtonClick = tracks::onButtonClicked,
                        onAudioSelected = tracks::onAudioSelected,
                        onSubtitleSelected = tracks::onSubtitleSelected,
                        onLoadSubtitleFileClick = tracks::onLoadFileClicked,
                        onTracksMenuDismiss = tracks::onMenuDismissed,
                        onShareClick = controller::onShareClicked,
                        onOpenClick = controller::onLibraryClicked,
                        onSettingsClick = controller::onSettingsButtonClicked,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .windowInsetsPadding(WindowInsets.statusBarsIgnoringVisibility)
                            .displayCutoutPadding()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    PlayerControls(
                        positionMs = controller.displayedPositionMs,
                        durationMs = model.durationMs,
                        isPlaying = model.isPlaying,
                        hasEnded = model.hasEnded,
                        skipSeconds = model.skipSeconds,
                        hasNext = controller.hasNextVideo,
                        onPreviousClick = controller::onPreviousClicked,
                        onNextClick = controller::onNextClicked,
                        onSkipClick = controller::onSkipClicked,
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
        if (controller.libraryVisible) {
            LibraryScreen(
                controller = library,
                onClose = if (model.hasVideo) controller::onLibraryClosed else null,
                onOpenVideo = { openVideo(it.uri) },
                onBrowseFiles = controller::onBrowseFilesClicked,
                onAllowAccess = controller::onAllowAccessClicked,
                onOpenAppSettings = {
                    val settings = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    context.startActivity(settings)
                },
            )
        }
        // The video keeps playing underneath, so the live frame rate on the page is meaningful.
        if (controller.settingsVisible) SettingsScreen(model = model, controller = controller)
    }
}

private fun TrackOption.toItem() = TrackItem(id = id, title = trackTitle(this), selected = selected)
