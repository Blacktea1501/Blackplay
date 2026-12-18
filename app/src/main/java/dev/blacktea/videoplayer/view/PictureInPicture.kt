package dev.blacktea.videoplayer.view

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import dev.blacktea.videoplayer.R
import dev.blacktea.videoplayer.controller.PlayerController
import kotlin.math.roundToInt

/**
 * Platform glue only: tells Android when and how the app may shrink to a floating window, and
 * tells the controller when that happens. The controller decides every rule.
 */
@Composable
fun PictureInPictureEffect(controller: PlayerController) {
    val activity = LocalContext.current as? ComponentActivity ?: return
    val canEnter = controller.canEnterPictureInPicture
    val aspectRatio = controller.pictureInPictureAspectRatio

    // From Android 12 the system enters the window by itself when the user leaves; before, the app has to ask.
    val showsPause = controller.pictureInPictureShowsPause
    val params = remember(canEnter, aspectRatio, showsPause) {
        val builder = PictureInPictureParams.Builder()
            .setActions(listOf(playPauseAction(activity, showsPause)))
            .setAspectRatio(Rational((aspectRatio * RATIO_PRECISION).roundToInt(), RATIO_PRECISION))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) builder.setAutoEnterEnabled(canEnter)
        builder.build()
    }
    LaunchedEffect(params) { activity.setPictureInPictureParams(params) }

    val currentParams by rememberUpdatedState(params)
    val currentCanEnter by rememberUpdatedState(canEnter)
    DisposableEffect(activity) {
        val onLeave = Runnable {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && currentCanEnter) activity.enterPictureInPictureMode(currentParams)
        }
        val onModeChanged = Consumer<PictureInPictureModeChangedInfo> { info ->
            controller.onPictureInPictureModeChanged(info.isInPictureInPictureMode)
            // Closing the window stops the activity before this call arrives; shrinking and growing do not.
            if (!info.isInPictureInPictureMode && activity.lifecycle.currentState == Lifecycle.State.CREATED) {
                controller.onPictureInPictureDismissed()
            }
        }
        // The window's button sends a broadcast to the app; only this app can send it.
        val buttonReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.action == ACTION_PLAY_PAUSE) controller.onPictureInPictureButtonClicked()
            }
        }
        ContextCompat.registerReceiver(activity, buttonReceiver, IntentFilter(ACTION_PLAY_PAUSE), ContextCompat.RECEIVER_NOT_EXPORTED)
        activity.addOnUserLeaveHintListener(onLeave)
        activity.addOnPictureInPictureModeChangedListener(onModeChanged)
        onDispose {
            activity.removeOnUserLeaveHintListener(onLeave)
            activity.removeOnPictureInPictureModeChangedListener(onModeChanged)
            activity.unregisterReceiver(buttonReceiver)
        }
    }
}

private const val RATIO_PRECISION = 1000
private const val ACTION_PLAY_PAUSE = "dev.blacktea.videoplayer.PIP_PLAY_PAUSE"

/** The play or pause button shown in the floating window. */
private fun playPauseAction(context: Context, showsPause: Boolean): RemoteAction {
    val title = context.getString(if (showsPause) R.string.pip_pause else R.string.pip_play)
    val icon = Icon.createWithResource(context, if (showsPause) R.drawable.ic_pip_pause else R.drawable.ic_pip_play)
    val intent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(ACTION_PLAY_PAUSE).setPackage(context.packageName),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    return RemoteAction(icon, title, title, intent)
}
