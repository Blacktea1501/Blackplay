package dev.blacktea.videoplayer.controller

import dev.blacktea.videoplayer.model.MemoryPlayerSettings
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

/** The first-start permission request, the library pausing the video, and the back gesture. */
class NavigationTest {
    private val model = FakePlayerModel()
    private val settings = MemoryPlayerSettings()

    private fun TestScope.newController() = PlayerController(model, backgroundScope, settings, clock = { 0L })

    @Test
    fun `the first start asks for the permission, once`() = runTest {
        val controller = newController()
        controller.onAppStarted(hasStoragePermission = false)
        assertTrue(controller.permissionRequested)
        assertTrue(settings.storagePermissionAsked)

        controller.onPermissionDialogLaunched()
        controller.onPermissionResult(granted = false)
        controller.onAppStarted(hasStoragePermission = false)
        assertFalse("already asked, so not again", controller.permissionRequested)
    }

    @Test
    fun `the permission dialog is asked for until it is shown, then no more`() = runTest {
        val controller = newController()
        controller.onAllowAccessClicked()
        assertTrue(controller.permissionRequested)
        // A screen drawn again while the dialog is open must not open a second one.
        controller.onPermissionDialogLaunched()
        assertFalse(controller.permissionRequested)
    }

    @Test
    fun `no request when the permission is already granted`() = runTest {
        val controller = newController()
        controller.onAppStarted(hasStoragePermission = true)
        assertFalse(controller.permissionRequested)
        assertFalse(settings.storagePermissionAsked)
    }

    @Test
    fun `refusing the start-up request shows no message`() = runTest {
        val controller = newController()
        controller.onAppStarted(hasStoragePermission = false)
        controller.onPermissionDialogLaunched()
        controller.onPermissionResult(granted = false)
        assertFalse(controller.permissionRequested)
        assertFalse(controller.permissionDenied)
        assertFalse("no video from another app was waiting", controller.externalRequestFinished)
    }

    @Test
    fun `the library button pauses a playing video and shows the library`() = runTest {
        val controller = newController()
        model.isPlaying = true
        assertFalse(controller.libraryVisible)
        controller.onLibraryClicked()
        assertFalse(model.isPlaying)
        assertTrue(controller.libraryVisible)
    }

    @Test
    fun `closing the library resumes a video that was playing`() = runTest {
        val controller = newController()
        model.isPlaying = true
        controller.onLibraryClicked()
        controller.onLibraryClosed()
        assertTrue(model.isPlaying)
        assertFalse(controller.libraryVisible)
    }

    @Test
    fun `closing the library keeps a video paused that was paused`() = runTest {
        val controller = newController()
        model.isPlaying = false
        controller.onLibraryClicked()
        controller.onLibraryClosed()
        assertFalse(model.isPlaying)
        assertEquals(0, model.plays)
    }

    @Test
    fun `with no video open the library is the home screen`() = runTest {
        val controller = newController()
        model.hasVideo = false
        model.isPlaying = true
        assertTrue(controller.libraryVisible)
        controller.onLibraryClicked()
        controller.onLibraryClosed()
        assertEquals(0, model.plays)
    }

    @Test
    fun `the library shows the system bars and lets the screen sleep`() = runTest {
        val controller = newController()
        assertTrue(controller.systemBarsHidden)
        assertTrue(controller.keepScreenOn)
        controller.onLibraryClicked()
        assertFalse(controller.systemBarsHidden)
        assertFalse(controller.keepScreenOn)
    }

    @Test
    fun `browse files asks the view for the system picker once`() = runTest {
        val controller = newController()
        controller.onBrowseFilesClicked()
        assertTrue(controller.pickerRequested)
        controller.onPickerLaunched()
        assertFalse(controller.pickerRequested)
    }

    @Test
    fun `allow access asks for the permission`() = runTest {
        val controller = newController()
        controller.onAllowAccessClicked()
        assertTrue(controller.permissionRequested)
    }

    @Test
    fun `back closes the video and shows the library`() = runTest {
        val controller = newController()
        controller.onBackPressed()
        assertEquals(1, model.closes)
        assertTrue(controller.libraryVisible)
    }

    @Test
    fun `back does nothing when no video is open`() = runTest {
        val controller = newController()
        model.hasVideo = false
        controller.onBackPressed()
        assertEquals(0, model.closes)
    }

    @Test
    fun `back during a hold gives the speed back`() = runTest {
        val controller = newController()
        model.playbackSpeed = 1.5f
        controller.hold.onStarted()
        controller.onBackPressed()
        assertEquals(1.5f, model.playbackSpeed)
        assertEquals(null, controller.hold.speed)
    }

    @Test
    fun `back resets zoom, scrubbing and the speed menu`() = runTest {
        val controller = newController()
        controller.doubleTap(500f, 1000f, 2000f)
        controller.scrubber.onScrubStarted()
        controller.onSpeedButtonClicked()
        controller.onBackPressed()
        assertEquals(1f, controller.zoom.scale)
        assertFalse(controller.scrubber.scrubbing)
        assertFalse(controller.speedMenuVisible)
        assertTrue(controller.controlsVisible)
    }

    @Test
    fun `closing the library after back does not restart the closed video`() = runTest {
        val controller = newController()
        controller.onBackPressed()
        controller.onLibraryClosed()
        assertEquals(0, model.plays)
    }
}
