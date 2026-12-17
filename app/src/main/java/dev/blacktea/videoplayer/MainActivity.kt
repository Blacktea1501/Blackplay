package dev.blacktea.videoplayer

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.blacktea.videoplayer.controller.PlayerController
import dev.blacktea.videoplayer.model.PlayerModel
import dev.blacktea.videoplayer.view.PlayerScreen
import dev.blacktea.videoplayer.view.theme.VideoplayerTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            VideoplayerTheme {
                PlayerApp()
            }
        }
    }
}

/** Wires the model, controller and view together and ties their lifetime to the composition. */
@Composable
private fun PlayerApp() {
    val context = LocalContext.current
    val model = remember { PlayerModel(context) }
    val scope = remember { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    val controller = remember { PlayerController(model, scope) }
    DisposableEffect(Unit) {
        onDispose {
            scope.cancel()
            model.release()
        }
    }
    PlayerScreen(model = model, controller = controller)
}
