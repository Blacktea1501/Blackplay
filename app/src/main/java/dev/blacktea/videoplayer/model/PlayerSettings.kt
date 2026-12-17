package dev.blacktea.videoplayer.model

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/** User settings, kept on the device so they survive restarts. */
class PlayerSettings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("player_settings", Context.MODE_PRIVATE)

    /** How far the skip buttons jump, in seconds. */
    var skipSeconds by mutableIntStateOf(prefs.getInt(KEY_SKIP_SECONDS, DEFAULT_SKIP_SECONDS))
        private set

    fun changeSkipSeconds(seconds: Int) {
        skipSeconds = seconds
        prefs.edit().putInt(KEY_SKIP_SECONDS, seconds).apply()
    }

    companion object {
        const val DEFAULT_SKIP_SECONDS = 10
        val SKIP_OPTIONS = listOf(5, 10, 15, 30, 60)
        private const val KEY_SKIP_SECONDS = "skip_seconds"
    }
}
