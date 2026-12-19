package dev.blacktea.videoplayer

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.IntentCompat
import dev.blacktea.videoplayer.controller.*
import dev.blacktea.videoplayer.model.*
import dev.blacktea.videoplayer.view.PlayerScreen
import dev.blacktea.videoplayer.view.theme.VideoplayerTheme
import kotlinx.coroutines.*

class MainActivity : ComponentActivity() {
    /** A video another app asked us to open ("Open with" or "Share"). Null when we were started normally. */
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
        this.intent = intent
        readVideoFrom(intent)
    }

    private fun forgetExternalVideo() {
        externalVideoUri = null
        intent = Intent()
    }

    private fun readVideoFrom(intent: Intent) {
        when (intent.action) {
            Intent.ACTION_VIEW -> externalVideoUri = intent.data
            // "Share" from another app: the video comes as an extra, not as the intent's data.
            Intent.ACTION_SEND -> externalVideoUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        }
    }
}

/** Wires the model, controller and view together and ties their lifetime to the composition. */
@Composable
private fun PlayerApp(externalVideoUri: Uri?, resumeCount: Int, onExternalVideoOpened: () -> Unit) {
    val context = LocalContext.current
    val model = remember { ExoPlayerModel(context) }
    val scope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    val library = remember { LibraryController(MediaStoreVideoLibrary(context), scope, PreferencesPinnedFolderStore(context), PreferencesFavoriteStore(context), PreferencesSortStore(context)) { name -> folderLabel(context, name) } }
    val controller = remember {
        PlayerController(model, scope, playlist = { library.playlistAround(model.videoId) })
            .also { library.onVideosTrashed = it::onVideosRemoved }
    }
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

/** The name of a folder to show people: the two names that are no real folders are translated, other folders show as they are called. */
private fun folderLabel(context: Context, name: String): String = when (name) {
    FAVORITES_FOLDER -> context.getString(R.string.folder_favorites)
    "" -> context.getString(R.string.folder_other)
    else -> name
}
