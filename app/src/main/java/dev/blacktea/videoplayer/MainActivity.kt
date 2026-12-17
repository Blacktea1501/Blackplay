package dev.blacktea.videoplayer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.blacktea.videoplayer.player.PlayerScreen
import dev.blacktea.videoplayer.ui.theme.VideoplayerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VideoplayerTheme {
                PlayerScreen()
            }
        }
    }
}
