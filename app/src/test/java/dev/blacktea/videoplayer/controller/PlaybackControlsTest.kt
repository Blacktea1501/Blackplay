package dev.blacktea.videoplayer.controller

import dev.blacktea.videoplayer.model.MemoryPlayerSettings
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

class PlaybackControlsTest {
    private val model = FakePlayerModel()
    private val settings = MemoryPlayerSettings()

    private fun TestScope.newController() = PlayerController(model, backgroundScope, settings, clock = { 0L })

    @Test
    fun `skip buttons jump by the skip interval`() = runTest {
        settings.skipSeconds = 15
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
        assertFalse(model.isPlaying)
        assertEquals(1, model.loopToggles)
        controller.onPlayPauseClicked()
        assertTrue(model.isPlaying)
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
        assertEquals(10_000L, controller.scrubber.displayedPositionMs)
        controller.scrubber.onScrubStarted()
        controller.scrubber.onScrubChanged(0.5f)
        assertEquals(50_000L, controller.scrubber.displayedPositionMs)
    }

    @Test
    fun `the picture follows the finger while dragging`() = runTest {
        val controller = newController()
        controller.scrubber.onScrubStarted()
        controller.scrubber.onScrubChanged(0.25f)
        controller.scrubber.onScrubChanged(0.75f)
        assertEquals(listOf(25_000L, 75_000L), model.seeks)
    }

    @Test
    fun `dragging uses scrubbing mode and letting go seeks exactly`() = runTest {
        val controller = newController()
        controller.scrubber.onScrubStarted()
        controller.scrubber.onScrubChanged(0.5f)
        controller.scrubber.onScrubFinished()
        assertEquals(listOf(true, false), model.scrubbingModeChanges)
        assertEquals(listOf(50_000L, 50_000L), model.seeks)
        assertFalse(controller.scrubber.scrubbing)
    }

    @Test
    fun `a playing video pauses while dragging and carries on after`() = runTest {
        val controller = newController()
        model.isPlaying = true
        controller.scrubber.onScrubStarted()
        assertFalse(model.isPlaying)
        controller.scrubber.onScrubFinished()
        assertTrue(model.isPlaying)
    }

    @Test
    fun `a paused video stays paused after dragging`() = runTest {
        val controller = newController()
        model.isPlaying = false
        controller.scrubber.onScrubStarted()
        controller.scrubber.onScrubFinished()
        assertFalse(model.isPlaying)
        assertEquals(0, model.plays)
    }

    @Test
    fun `a video dragged to its end does not restart`() = runTest {
        val controller = newController()
        model.isPlaying = true
        controller.scrubber.onScrubStarted()
        controller.scrubber.onScrubChanged(1f)
        model.hasEnded = true
        controller.scrubber.onScrubFinished()
        assertFalse(model.isPlaying)
    }

    @Test
    fun `settings choices reach the settings`() = runTest {
        val controller = newController()
        controller.onSkipSecondsSelected(30)
        controller.onAutoHideToggled(false)
        controller.onAutoHideSecondsSelected(10)
        controller.onFadeToggled(false)
        assertEquals(30, settings.skipSeconds)
        assertFalse(settings.autoHideControls)
        assertEquals(10, settings.autoHideSeconds)
        assertFalse(settings.fadeControls)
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
