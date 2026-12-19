package dev.blacktea.videoplayer.controller

import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

/** The floating window: when leaving the app may shrink it, its shape, and what the controller does in it. */
class PictureInPictureTest {
    private val model = FakePlayerModel()

    private fun TestScope.newController() = PlayerController(model, backgroundScope, clock = { 0L })

    @Test
    fun `a playing video may enter the floating window`() = runTest {
        assertTrue(newController().canEnterPictureInPicture)
    }

    @Test
    fun `a paused video may not`() = runTest {
        model.isPlaying = false
        assertFalse(newController().canEnterPictureInPicture)
    }

    @Test
    fun `no video, the library and the settings page may not`() = runTest {
        val controller = newController()
        controller.onLibraryClicked()
        assertFalse(controller.canEnterPictureInPicture)
        controller.onLibraryClosed()
        controller.onSettingsButtonClicked()
        assertFalse(controller.canEnterPictureInPicture)
        controller.onSettingsClosed()
        model.hasVideo = false
        assertFalse(controller.canEnterPictureInPicture)
    }

    @Test
    fun `dragging the seek bar may not`() = runTest {
        val controller = newController()
        controller.scrubber.onScrubStarted()
        assertFalse(controller.canEnterPictureInPicture)
    }

    @Test
    fun `the window takes the shape of the video`() = runTest {
        model.videoAspectRatio = 4f / 3f
        assertEquals(4f / 3f, newController().pictureInPictureAspectRatio, 0f)
    }

    @Test
    fun `an unknown shape is 16 to 9`() = runTest {
        model.videoAspectRatio = null
        assertEquals(16f / 9f, newController().pictureInPictureAspectRatio, 0f)
    }

    @Test
    fun `shapes Android refuses are limited`() = runTest {
        val controller = newController()
        model.videoAspectRatio = 5f
        assertEquals(2.39f, controller.pictureInPictureAspectRatio, 0f)
        model.videoAspectRatio = 0.1f
        assertEquals(1f / 2.39f, controller.pictureInPictureAspectRatio, 0f)
    }

    @Test
    fun `entering the window hides the controls and the zoom`() = runTest {
        val controller = newController()
        controller.zoom.onGesture(0f, 0f, 0f, 0f, 2f, 1000f, 500f)
        controller.onSpeedButtonClicked()
        controller.onPictureInPictureModeChanged(true)
        assertTrue(controller.pictureInPictureActive)
        assertFalse(controller.controlsVisible)
        assertFalse(controller.speedMenuVisible)
        assertEquals(1f, controller.zoom.scale, 0f)
    }

    @Test
    fun `growing back shows the controls again`() = runTest {
        val controller = newController()
        controller.onPictureInPictureModeChanged(true)
        controller.onPictureInPictureModeChanged(false)
        assertFalse(controller.pictureInPictureActive)
        assertTrue(controller.controlsVisible)
    }

    @Test
    fun `the button shows pause while playing and play when paused`() = runTest {
        val controller = newController()
        assertTrue(controller.pictureInPictureShowsPause)
        model.isPlaying = false
        assertFalse(controller.pictureInPictureShowsPause)
    }

    @Test
    fun `the button pauses a playing video and plays a paused one`() = runTest {
        val controller = newController()
        controller.onPictureInPictureButtonClicked()
        assertFalse(model.isPlaying)
        controller.onPictureInPictureButtonClicked()
        assertTrue(model.isPlaying)
    }

    @Test
    fun `closing the window pauses the video`() = runTest {
        val controller = newController()
        controller.onPictureInPictureModeChanged(true)
        controller.onPictureInPictureDismissed()
        assertFalse(model.isPlaying)
        assertFalse(controller.pictureInPictureActive)
    }

    @Test
    fun `closing the window keeps an already paused video paused`() = runTest {
        model.isPlaying = false
        newController().onPictureInPictureDismissed()
        assertFalse(model.isPlaying)
        assertEquals(0, model.plays)
    }
}
