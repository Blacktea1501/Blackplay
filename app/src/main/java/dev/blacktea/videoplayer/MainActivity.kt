package dev.blacktea.videoplayer

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import dev.blacktea.videoplayer.controller.LibraryController
import dev.blacktea.videoplayer.controller.PlayerController
import dev.blacktea.videoplayer.model.ExoPlayerModel
import dev.blacktea.videoplayer.model.MediaStoreVideoLibrary
import dev.blacktea.videoplayer.view.PlayerScreen
import dev.blacktea.videoplayer.view.theme.VideoplayerTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class MainActivity : ComponentActivity() {
    /** A video another app asked us to open ("Open with"). Null when we were started normally. */
    private var externalVideoUri by mutableStateOf<Uri?>(null)

    /** Counts how often the app came to the front, so the library can check the permission again. */
    private var resumeCount by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Read it on every start, not only fresh ones: Android can restart the app while a
        // permission dialog is open, and the requested video must still open afterwards.
        // It is cleared once opened, so a later restart does not reopen it.
        readVideoFrom(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            VideoplayerTheme {
                PlayerApp(externalVideoUri, resumeCount, onExternalVideoOpened = ::forgetExternalVideo)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeCount++
    }

    // Called instead of onCreate when the app is already open and another app opens a video in it.
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readVideoFrom(intent)
    }

    private fun forgetExternalVideo() {
        externalVideoUri = null
        setIntent(Intent())
    }

    private fun readVideoFrom(intent: Intent) {
        if (intent.action == Intent.ACTION_VIEW) externalVideoUri = intent.data
    }
}

/** Wires the model, controller and view together and ties their lifetime to the composition. */
@Composable
private fun PlayerApp(externalVideoUri: Uri?, resumeCount: Int, onExternalVideoOpened: () -> Unit) {
    val context = LocalContext.current
    val model = remember { ExoPlayerModel(context) }
    val scope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    val controller = remember { PlayerController(model, scope) }
    val library = remember { LibraryController(MediaStoreVideoLibrary(context), scope) }
    DisposableEffect(Unit) {
        onDispose {
            scope.cancel()
            model.release()
        }
    }
    PlayerScreen(
        model = model,
        player = model.videoPlayer,
        controller = controller,
        library = library,
        accessCheckCount = resumeCount,
        externalVideoUri = externalVideoUri,
        onExternalVideoOpened = onExternalVideoOpened,
    )
}
