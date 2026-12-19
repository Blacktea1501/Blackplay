package dev.blacktea.videoplayer.model

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlayerSettingsTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Before
    fun clearSavedSettings() {
        context.getSharedPreferences("player_settings", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun startsWithDefaults() {
        val settings = PreferencesPlayerSettings(context)
        assertEquals(PlayerSettings.DEFAULT_SKIP_SECONDS, settings.skipSeconds)
        assertTrue(settings.autoHideControls)
        assertEquals(PlayerSettings.DEFAULT_AUTO_HIDE_SECONDS, settings.autoHideSeconds)
        assertTrue(settings.fadeControls)
        assertFalse(settings.storagePermissionAsked)
    }

    @Test
    fun changesSurviveARestart() {
        PreferencesPlayerSettings(context).apply {
            changeSkipSeconds(30)
            changeAutoHideControls(false)
            changeAutoHideSeconds(15)
            changeFadeControls(false)
            markStoragePermissionAsked()
        }
        // A new instance reads what the first one saved, like after the app restarts.
        val reloaded = PreferencesPlayerSettings(context)
        assertEquals(30, reloaded.skipSeconds)
        assertFalse(reloaded.autoHideControls)
        assertEquals(15, reloaded.autoHideSeconds)
        assertFalse(reloaded.fadeControls)
        assertTrue(reloaded.storagePermissionAsked)
    }
}
