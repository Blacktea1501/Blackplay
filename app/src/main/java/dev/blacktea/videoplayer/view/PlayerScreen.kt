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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.media3.common.Player
import dev.blacktea.videoplayer.R
import dev.blacktea.videoplayer.controller.*
import dev.blacktea.videoplayer.model.PlaybackError
import dev.blacktea.videoplayer.model.PlayerModel
import dev.blacktea.videoplayer.model.PlayerSettings
import dev.blacktea.videoplayer.model.TrackOption
import dev.blacktea.videoplayer.util.trackTitle
import dev.blacktea.videoplayer.view.components.*
import dev.blacktea.videoplayer.view.theme.*

/** How long the controls take to fade in and out. Out is slower, so it reads as a gentle fade. */
private const val CONTROLS_FADE_IN_MS = 200
private const val CONTROLS_FADE_OUT_MS = 800

/** The player screen. It draws the model's state and the settings, and forwards every action to the controller. */
@Composable
fun PlayerScreen(
    model: PlayerModel,
    settings: PlayerSettings,
    player: Player,
    controller: PlayerController,
    library: LibraryController,
    modifier: Modifier = Modifier,
    externalVideoUri: Uri? = null,
    onExternalVideoHandled: () -> Unit = {},
) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) controller.onVideoPicked(uri)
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
    val view = LocalView.current
    // Back from a video shows the library, or returns to the app that sent the video; back from the library over a video returns to the video.
    // The settings page handles its own back.
    BackHandler(enabled = model.hasVideo && !controller.libraryVisible, onBack = {
        if (controller.backLeavesApp) (view.context as? Activity)?.finish() else controller.onBackPressed()
    })
    BackHandler(enabled = model.hasVideo && controller.libraryRequested, onBack = controller::onLibraryClosed)
    // Platform glue only: the controller decides when the permission is needed and what follows.
    val context = LocalContext.current
    // Platform glue only: the controller decides when the video is shared and which one.
    LaunchedEffect(controller.shareRequested) {
        val uri = controller.shareUri
        if (uri != null) context.shareVideos(listOf(uri))
        if (controller.shareRequested) controller.onShareLaunched()
    }
    // Platform glue only: the controller decides what the permission means for the library. Checked each time the app
    // comes to the front, because the user may have changed the permission in the system settings meanwhile.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { library.onAccessChecked(context.hasVideoReadPermission()) }
    // Platform glue only: tells the controller whether the app can be seen. A floating window counts, as it stays started.
    LifecycleStartEffect(controller) {
        controller.onAppVisible()
        onStopOrDispose { controller.onAppHidden() }
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        controller.onPermissionResult(granted)
    }
    LaunchedEffect(controller.permissionRequested) {
        if (controller.permissionRequested) {
            permissionLauncher.launch(VideoReadPermission)
            controller.onPermissionDialogLaunched()
        }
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
        }
    }
    LaunchedEffect(Unit) { controller.onAppStarted(context.hasVideoReadPermission()) }
    LaunchedEffect(externalVideoUri) {
        externalVideoUri?.let { controller.onExternalVideoReceived(it, context.hasVideoReadPermission()) }
    }
    // Platform glue only: the controller decides when the request from the other app is finished.
    LaunchedEffect(controller.externalRequestFinished) {
        if (controller.externalRequestFinished) {
            onExternalVideoHandled()
            controller.onExternalRequestDropped()
        }
    }

    // Platform glue only: the controller decides when the bars are hidden.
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

    val hold = controller.hold
    val scrubber = controller.scrubber
    val zoom = controller.zoom
    Box(modifier = modifier.fillMaxSize().background(ScreenColor)) {
        if (model.videoUri != null) {
            VideoSurface(
                player = player,
                onTap = controller.taps::onPictureTapped,
                canStartHold = hold::canStart,
                onHoldStart = hold::onStarted,
                onHoldDrag = hold::onDragged,
                onHoldEnd = hold::onEnded,
                canStartSeek = scrubber::canStartSwipeSeek,
                seekVerdict = scrubber::swipeVerdict,
                onSeekStart = scrubber::onSwipeSeekStarted,
                onSeekDrag = scrubber::onSwipeSeekDragged,
                onSeekEnd = scrubber::onSwipeSeekEnded,
                zoom = zoom.scale,
                panX = zoom.panX,
                panY = zoom.panY,
                onZoomGesture = zoom::onGesture,
            )
            model.playbackError?.let { error ->
                Text(
                    text = stringResource(error.messageRes()),
                    color = ContentColor,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.align(Alignment.Center).padding(horizontal = 32.dp).widthIn(max = 560.dp),
                )
            }
            controller.taps.skipFlash?.let { flash ->
                SkipFlashLabel(
                    forward = flash.forward,
                    seconds = flash.seconds,
                    modifier = Modifier
                        .align(if (flash.forward) Alignment.CenterEnd else Alignment.CenterStart)
                        .displayCutoutPadding()
                        .padding(horizontal = 48.dp),
                )
            }
            scrubber.swipeSeekDeltaMs?.let { delta ->
                SwipeSeekLabel(
                    positionMs = scrubber.displayedPositionMs,
                    deltaMs = delta,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            hold.speed?.let { speed ->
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
                enter = if (settings.fadeControls) fadeIn(tween(CONTROLS_FADE_IN_MS)) else EnterTransition.None,
                exit = if (settings.fadeControls) fadeOut(tween(CONTROLS_FADE_OUT_MS)) else ExitTransition.None,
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
                        positionMs = scrubber.displayedPositionMs,
                        durationMs = model.durationMs,
                        isPlaying = model.isPlaying,
                        hasEnded = model.hasEnded,
                        skipSeconds = settings.skipSeconds,
                        hasNext = controller.hasNextVideo,
                        onPreviousClick = controller::onPreviousClicked,
                        onNextClick = controller::onNextClicked,
                        onSkipClick = controller::onSkipClicked,
                        onStepClick = controller::onStepClicked,
                        onPlayPauseClick = controller::onPlayPauseClicked,
                        onScrubStart = scrubber::onScrubStarted,
                        onScrub = scrubber::onScrubChanged,
                        onScrubEnd = scrubber::onScrubFinished,
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }
        }
        if (controller.libraryVisible) {
            LibraryScreen(
                controller = library,
                onClose = if (model.hasVideo) controller::onLibraryClosed else null,
                onBrowseFiles = controller::onBrowseFilesClicked,
                onAllowAccess = controller::onAllowAccessClicked,
                onOpenAppSettings = {
                    val settings = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                    context.startActivity(settings)
                },
            )
        }
        // The video keeps playing underneath, so the live frame rate on the page is meaningful.
        if (controller.settingsVisible) SettingsScreen(model = model, settings = settings, controller = controller)
    }
}

private fun TrackOption.toItem() = TrackItem(id = id, title = trackTitle(this), selected = selected)

private fun PlaybackError.messageRes(): Int = when (this) {
    PlaybackError.UNREADABLE -> R.string.playback_error_unreadable
    PlaybackError.UNSUPPORTED -> R.string.playback_error_unsupported
    PlaybackError.OTHER -> R.string.playback_error_other
}
