package dev.blacktea.videoplayer.controller

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The first-start permission request, the file picker pausing the video, and the back gesture. */
class NavigationTest {
    private val model = FakePlayerModel()

    private fun TestScope.newController() = PlayerController(model, backgroundScope, clock = { 0L })

    @Test
    fun `the first start asks for the permission, once`() = runTest {
        val controller = newController()
        controller.onAppStarted(hasStoragePermission = false)
        assertTrue(controller.permissionRequested)
        assertTrue(model.storagePermissionAsked)

        controller.onPermissionResult(granted = false)
        controller.onAppStarted(hasStoragePermission = false)
        assertFalse("already asked, so not again", controller.permissionRequested)
    }

    @Test
    fun `no request when the permission is already granted`() = runTest {
        val controller = newController()
        controller.onAppStarted(hasStoragePermission = true)
        assertFalse(controller.permissionRequested)
        assertFalse(model.storagePermissionAsked)
    }

    @Test
    fun `refusing the start-up request shows no message`() = runTest {
        val controller = newController()
        controller.onAppStarted(hasStoragePermission = false)
        controller.onPermissionResult(granted = false)
        assertFalse(controller.permissionRequested)
        assertFalse(controller.permissionDenied)
    }

    @Test
    fun `open pauses a playing video and requests the picker`() = runTest {
        val controller = newController()
        model.isPlaying = true
        controller.onOpenClicked()
        assertFalse(model.isPlaying)
        assertTrue(controller.pickerRequested)
        controller.onPickerLaunched()
        assertFalse(controller.pickerRequested)
    }

    @Test
    fun `cancelling the picker resumes a video that was playing`() = runTest {
        val controller = newController()
        model.isPlaying = true
        controller.onOpenClicked()
        controller.onPickerCancelled()
        assertTrue(model.isPlaying)
    }

    @Test
    fun `cancelling the picker keeps a video paused that was paused`() = runTest {
        val controller = newController()
        model.isPlaying = false
        controller.onOpenClicked()
        controller.onPickerCancelled()
        assertFalse(model.isPlaying)
        assertEquals(0, model.playPauseToggles)
    }

    @Test
    fun `open with no video open does not touch playback`() = runTest {
        val controller = newController()
        model.hasVideo = false
        model.isPlaying = true
        controller.onOpenClicked()
        assertEquals(0, model.playPauseToggles)
        assertTrue(controller.pickerRequested)
    }

    @Test
    fun `back closes the video and opens the picker`() = runTest {
        val controller = newController()
        controller.onBackPressed()
        assertEquals(1, model.closes)
        assertTrue(controller.pickerRequested)
    }

    @Test
    fun `back does nothing when no video is open`() = runTest {
        val controller = newController()
        model.hasVideo = false
        controller.onBackPressed()
        assertEquals(0, model.closes)
        assertFalse(controller.pickerRequested)
    }

    @Test
    fun `back during a hold gives the speed back`() = runTest {
        val controller = newController()
        model.playbackSpeed = 1.5f
        controller.onHoldStarted()
        controller.onBackPressed()
        assertEquals(1.5f, model.playbackSpeed)
        assertEquals(null, controller.holdSpeed)
    }

    @Test
    fun `back resets zoom, scrubbing and the speed menu`() = runTest {
        val controller = newController()
        controller.onZoomDoubleTapped(1000f, 2000f)
        controller.onScrubStarted()
        controller.onSpeedButtonClicked()
        controller.onBackPressed()
        assertEquals(1f, controller.zoom)
        assertFalse(controller.scrubbing)
        assertFalse(controller.speedMenuVisible)
        assertTrue(controller.controlsVisible)
    }

    @Test
    fun `cancelling the picker after back does not restart the closed video`() = runTest {
        val controller = newController()
        controller.onBackPressed()
        controller.onPickerCancelled()
        assertEquals(0, model.playPauseToggles)
    }
}
