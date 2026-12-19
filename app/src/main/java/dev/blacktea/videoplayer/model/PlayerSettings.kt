package dev.blacktea.videoplayer.model

import android.content.Context
import androidx.compose.runtime.*
import androidx.core.content.edit

/**
 * The user's settings. The values are observable, so the settings page and the controls redraw when one changes.
 * The controller changes them; a fake one lets tests run without a device.
 */
interface PlayerSettings {
    /** How far the skip buttons jump, in seconds. */
    val skipSeconds: Int

    /** Whether the controls hide themselves after a few seconds without interaction. */
    val autoHideControls: Boolean

    /** How many seconds without interaction before the controls hide. */
    val autoHideSeconds: Int

    /** Whether the controls fade in and out instead of appearing and disappearing at once. */
    val fadeControls: Boolean

    /** True once the app has asked for the video permission, so it does not ask again on every start. */
    val storagePermissionAsked: Boolean

    fun changeSkipSeconds(seconds: Int)
    fun changeAutoHideControls(enabled: Boolean)
    fun changeAutoHideSeconds(seconds: Int)
    fun changeFadeControls(enabled: Boolean)
    fun markStoragePermissionAsked()

    companion object {
        const val DEFAULT_AUTO_HIDE_SECONDS = 5
        val AUTO_HIDE_OPTIONS = listOf(3, 5, 10, 15, 30)
        const val DEFAULT_SKIP_SECONDS = 10
        val SKIP_OPTIONS = listOf(5, 10, 15, 30, 60)
    }
}

/** Keeps the settings on the device, so they survive restarts. */
class PreferencesPlayerSettings(context: Context) : PlayerSettings {
    private val prefs = context.applicationContext.getSharedPreferences("player_settings", Context.MODE_PRIVATE)

    override var skipSeconds by mutableIntStateOf(prefs.getInt(KEY_SKIP_SECONDS, PlayerSettings.DEFAULT_SKIP_SECONDS))
        private set
    override var autoHideControls by mutableStateOf(prefs.getBoolean(KEY_AUTO_HIDE, true))
        private set
    override var autoHideSeconds by mutableIntStateOf(prefs.getInt(KEY_AUTO_HIDE_SECONDS, PlayerSettings.DEFAULT_AUTO_HIDE_SECONDS))
        private set
    override var fadeControls by mutableStateOf(prefs.getBoolean(KEY_FADE, true))
        private set
    override var storagePermissionAsked by mutableStateOf(prefs.getBoolean(KEY_PERMISSION_ASKED, false))
        private set

    override fun changeSkipSeconds(seconds: Int) {
        skipSeconds = seconds
        prefs.edit { putInt(KEY_SKIP_SECONDS, seconds) }
    }

    override fun changeAutoHideControls(enabled: Boolean) {
        autoHideControls = enabled
        prefs.edit { putBoolean(KEY_AUTO_HIDE, enabled) }
    }

    override fun changeAutoHideSeconds(seconds: Int) {
        autoHideSeconds = seconds
        prefs.edit { putInt(KEY_AUTO_HIDE_SECONDS, seconds) }
    }

    override fun changeFadeControls(enabled: Boolean) {
        fadeControls = enabled
        prefs.edit { putBoolean(KEY_FADE, enabled) }
    }

    override fun markStoragePermissionAsked() {
        storagePermissionAsked = true
        prefs.edit { putBoolean(KEY_PERMISSION_ASKED, true) }
    }

    private companion object {
        const val KEY_SKIP_SECONDS = "skip_seconds"
        const val KEY_AUTO_HIDE = "auto_hide_controls"
        const val KEY_FADE = "fade_controls"
        const val KEY_AUTO_HIDE_SECONDS = "auto_hide_seconds"
        const val KEY_PERMISSION_ASKED = "storage_permission_asked"
    }
}

/** Keeps the settings only while the app runs. Tests set the values directly. */
class MemoryPlayerSettings(
    skipSeconds: Int = PlayerSettings.DEFAULT_SKIP_SECONDS,
    autoHideControls: Boolean = true,
    autoHideSeconds: Int = PlayerSettings.DEFAULT_AUTO_HIDE_SECONDS,
    fadeControls: Boolean = true,
    storagePermissionAsked: Boolean = false,
) : PlayerSettings {
    override var skipSeconds by mutableIntStateOf(skipSeconds)
    override var autoHideControls by mutableStateOf(autoHideControls)
    override var autoHideSeconds by mutableIntStateOf(autoHideSeconds)
    override var fadeControls by mutableStateOf(fadeControls)
    override var storagePermissionAsked by mutableStateOf(storagePermissionAsked)

    override fun changeSkipSeconds(seconds: Int) {
        skipSeconds = seconds
    }

    override fun changeAutoHideControls(enabled: Boolean) {
        autoHideControls = enabled
    }

    override fun changeAutoHideSeconds(seconds: Int) {
        autoHideSeconds = seconds
    }

    override fun changeFadeControls(enabled: Boolean) {
        fadeControls = enabled
    }

    override fun markStoragePermissionAsked() {
        storagePermissionAsked = true
    }
}
