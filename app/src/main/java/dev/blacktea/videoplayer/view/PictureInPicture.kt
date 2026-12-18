package dev.blacktea.videoplayer.view

import android.app.PictureInPictureParams
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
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
    val params = remember(canEnter, aspectRatio) {
        val builder = PictureInPictureParams.Builder()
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
        activity.addOnUserLeaveHintListener(onLeave)
        activity.addOnPictureInPictureModeChangedListener(onModeChanged)
        onDispose {
            activity.removeOnUserLeaveHintListener(onLeave)
            activity.removeOnPictureInPictureModeChangedListener(onModeChanged)
        }
    }
}

private const val RATIO_PRECISION = 1000
