package dev.blacktea.videoplayer

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.core.content.IntentCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import dev.blacktea.videoplayer.view.PlayerScreen
import dev.blacktea.videoplayer.view.theme.VideoplayerTheme

class MainActivity : ComponentActivity() {
    /** A video another app asked us to open ("Open with" or "Share"). Null when we were started normally. */
    private var externalVideoUri by mutableStateOf<Uri?>(null)

    /**
     * True once the video another app asked for was opened or refused. Saved with the activity, because after
     * the process was killed Android recreates the activity with the intent that first started it, and that
     * video must not replace the one restored from before.
     */
    private var externalVideoHandled = false

    /** Counts how often the app came to the front, so the library can check the permission again. */
    private var resumeCount by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Read it on every start until it is handled, not only on fresh ones: Android can restart the app
        // while a permission dialog is open, and the requested video must still open afterwards.
        externalVideoHandled = savedInstanceState?.getBoolean(KEY_EXTERNAL_VIDEO_HANDLED) ?: false
        if (!externalVideoHandled) readVideoFrom(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            VideoplayerTheme {
                PlayerApp(externalVideoUri, resumeCount, onExternalVideoHandled = ::forgetExternalVideo)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeCount++
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_EXTERNAL_VIDEO_HANDLED, externalVideoHandled)
    }

    // Called instead of onCreate when the app is already open and another app opens a video in it.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        this.intent = intent
        readVideoFrom(intent)
    }

    private fun forgetExternalVideo() {
        externalVideoUri = null
        externalVideoHandled = true
    }

    private fun readVideoFrom(intent: Intent) {
        externalVideoUri = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            // "Share" from another app: the video comes as an extra, not as the intent's data.
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
            else -> null
        } ?: return
        externalVideoHandled = false
    }
}

private const val KEY_EXTERNAL_VIDEO_HANDLED = "external_video_handled"

/** Draws the player screen for the model and controllers of the [PlayerViewModel], which outlive the activity. */
@Composable
private fun PlayerApp(externalVideoUri: Uri?, resumeCount: Int, onExternalVideoHandled: () -> Unit) {
    val viewModel: PlayerViewModel = viewModel()
    PlayerScreen(
        model = viewModel.model,
        player = viewModel.model.videoPlayer,
        controller = viewModel.controller,
        library = viewModel.library,
        accessCheckCount = resumeCount,
        externalVideoUri = externalVideoUri,
        onExternalVideoHandled = onExternalVideoHandled,
    )
}
