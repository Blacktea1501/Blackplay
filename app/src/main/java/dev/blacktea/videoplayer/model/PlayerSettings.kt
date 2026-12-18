package dev.blacktea.videoplayer.model

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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

    /** Whether the controls hide themselves after a few seconds without interaction. */
    var autoHideControls by mutableStateOf(prefs.getBoolean(KEY_AUTO_HIDE, true))
        private set

    fun changeAutoHideControls(enabled: Boolean) {
        autoHideControls = enabled
        prefs.edit().putBoolean(KEY_AUTO_HIDE, enabled).apply()
    }

    /** Whether the controls fade in and out instead of appearing and disappearing at once. */
    var fadeControls by mutableStateOf(prefs.getBoolean(KEY_FADE, true))
        private set

    fun changeFadeControls(enabled: Boolean) {
        fadeControls = enabled
        prefs.edit().putBoolean(KEY_FADE, enabled).apply()
    }

    /** How many seconds without interaction before the controls hide. */
    var autoHideSeconds by mutableIntStateOf(prefs.getInt(KEY_AUTO_HIDE_SECONDS, DEFAULT_AUTO_HIDE_SECONDS))
        private set

    fun changeAutoHideSeconds(seconds: Int) {
        autoHideSeconds = seconds
        prefs.edit().putInt(KEY_AUTO_HIDE_SECONDS, seconds).apply()
    }

    /** Whether the app has already asked for the video permission. */
    var storagePermissionAsked by mutableStateOf(prefs.getBoolean(KEY_PERMISSION_ASKED, false))
        private set

    fun markStoragePermissionAsked() {
        storagePermissionAsked = true
        prefs.edit().putBoolean(KEY_PERMISSION_ASKED, true).apply()
    }

    companion object {
        const val DEFAULT_AUTO_HIDE_SECONDS = 5
        val AUTO_HIDE_OPTIONS = listOf(3, 5, 10, 15, 30)
        const val DEFAULT_SKIP_SECONDS = 10
        val SKIP_OPTIONS = listOf(5, 10, 15, 30, 60)
        private const val KEY_SKIP_SECONDS = "skip_seconds"
        private const val KEY_AUTO_HIDE = "auto_hide_controls"
        private const val KEY_FADE = "fade_controls"
        private const val KEY_AUTO_HIDE_SECONDS = "auto_hide_seconds"
        private const val KEY_PERMISSION_ASKED = "storage_permission_asked"
    }
}
