package dev.blacktea.videoplayer.controller

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackControlsTest {
    private val model = FakePlayerModel()

    private fun TestScope.newController() = PlayerController(model, backgroundScope, clock = { 0L })

    @Test
    fun `skip buttons jump by the skip interval`() = runTest {
        model.skipSeconds = 15
        val controller = newController()
        controller.onSkipClicked(forward = true)
        controller.onSkipClicked(forward = false)
        assertEquals(listOf(15_000L, -15_000L), model.skips)
    }

    @Test
    fun `step buttons step one frame in their direction`() = runTest {
        val controller = newController()
        controller.onStepClicked(forward = true)
        controller.onStepClicked(forward = false)
        assertEquals(listOf(true, false), model.steps)
    }

    @Test
    fun `play and loop buttons reach the model`() = runTest {
        val controller = newController()
        controller.onPlayPauseClicked()
        controller.onLoopClicked()
        assertEquals(1, model.playPauseToggles)
        assertEquals(1, model.loopToggles)
    }

    @Test
    fun `picking a speed sets it and closes the menu`() = runTest {
        val controller = newController()
        controller.onSpeedButtonClicked()
        assertTrue(controller.speedMenuVisible)
        controller.onSpeedSelected(1.5f)
        assertEquals(1.5f, model.playbackSpeed)
        assertFalse(controller.speedMenuVisible)
    }

    @Test
    fun `the seek bar shows the drag position while dragging`() = runTest {
        model.positionMs = 10_000
        val controller = newController()
        assertEquals(10_000L, controller.displayedPositionMs)
        controller.onScrubStarted()
        controller.onScrubChanged(0.5f)
        assertEquals(50_000L, controller.displayedPositionMs)
    }

    @Test
    fun `the video only seeks when the drag ends`() = runTest {
        val controller = newController()
        controller.onScrubStarted()
        controller.onScrubChanged(0.25f)
        controller.onScrubChanged(0.75f)
        assertTrue(model.seeks.isEmpty())
        controller.onScrubFinished()
        assertEquals(listOf(75_000L), model.seeks)
        assertFalse(controller.scrubbing)
    }

    @Test
    fun `settings choices reach the model`() = runTest {
        val controller = newController()
        controller.onSkipSecondsSelected(30)
        controller.onAutoHideToggled(false)
        controller.onAutoHideSecondsSelected(10)
        controller.onFadeToggled(false)
        assertEquals(30, model.skipSeconds)
        assertFalse(model.autoHideControls)
        assertEquals(10, model.autoHideSeconds)
        assertFalse(model.fadeControls)
    }

    @Test
    fun `system bars hide and the screen stays on only while a video is open`() = runTest {
        val controller = newController()
        assertTrue(controller.systemBarsHidden)
        assertTrue(controller.keepScreenOn)
        model.hasVideo = false
        assertFalse(controller.systemBarsHidden)
        assertFalse(controller.keepScreenOn)
    }

    @Test
    fun `system bars show on the settings page`() = runTest {
        val controller = newController()
        controller.onSettingsButtonClicked()
        assertFalse(controller.systemBarsHidden)
        assertTrue(controller.keepScreenOn)
        controller.onSettingsClosed()
        assertTrue(controller.systemBarsHidden)
    }
}
