package dev.blacktea.videoplayer.controller

import dev.blacktea.videoplayer.model.MemoryPlayerSettings
import dev.blacktea.videoplayer.model.PlaybackError
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AutoHideTest {
    private val model = FakePlayerModel()
    private val settings = MemoryPlayerSettings()

    /** A controller whose clock is the test's virtual time, so waiting costs nothing. */
    private fun TestScope.newController() = PlayerController(model, backgroundScope, settings, clock = { currentTime })

    private suspend fun TestScope.waitMs(ms: Long) {
        advanceTimeBy(ms)
        runCurrent()
    }

    @Test
    fun `controls hide after the idle time`() = runTest {
        val controller = newController()
        waitMs(4_900)
        assertTrue(controller.controlsVisible)
        waitMs(300)
        assertFalse(controller.controlsVisible)
    }

    @Test
    fun `uses the delay from the settings`() = runTest {
        settings.autoHideSeconds = 15
        val controller = newController()
        waitMs(14_900)
        assertTrue(controller.controlsVisible)
        waitMs(300)
        assertFalse(controller.controlsVisible)
    }

    @Test
    fun `controls stay when auto-hide is off`() = runTest {
        settings.autoHideControls = false
        val controller = newController()
        waitMs(60_000)
        assertTrue(controller.controlsVisible)
    }

    @Test
    fun `an interaction restarts the countdown`() = runTest {
        val controller = newController()
        waitMs(4_000)
        controller.onLoopClicked()
        waitMs(4_000)
        assertTrue(controller.controlsVisible)
        waitMs(1_200)
        assertFalse(controller.controlsVisible)
    }

    @Test
    fun `controls stay while the seek bar is dragged`() = runTest {
        val controller = newController()
        controller.scrubber.onScrubStarted()
        waitMs(20_000)
        assertTrue(controller.controlsVisible)
        controller.scrubber.onScrubFinished()
        waitMs(5_200)
        assertFalse(controller.controlsVisible)
    }

    @Test
    fun `controls stay while the speed menu is open`() = runTest {
        val controller = newController()
        controller.onSpeedButtonClicked()
        waitMs(20_000)
        assertTrue(controller.controlsVisible)
    }

    @Test
    fun `controls stay while the settings page is open`() = runTest {
        val controller = newController()
        controller.onSettingsButtonClicked()
        waitMs(20_000)
        assertTrue(controller.controlsVisible)
    }

    @Test
    fun `controls stay while the video cannot play`() = runTest {
        model.playbackError = PlaybackError.UNSUPPORTED
        val controller = newController()
        waitMs(20_000)
        assertTrue(controller.controlsVisible)
    }

    @Test
    fun `controls stay while the screen is held`() = runTest {
        val controller = newController()
        controller.hold.onStarted()
        waitMs(20_000)
        assertTrue(controller.controlsVisible)
    }

    @Test
    fun `tapping the picture toggles the controls`() = runTest {
        val controller = newController()
        controller.tap(500f, 1000f, 500f)
        assertFalse(controller.controlsVisible)
        controller.tap(500f, 1000f, 500f)
        assertTrue(controller.controlsVisible)
    }

    @Test
    fun `nothing is checked while the app is out of sight`() = runTest {
        val controller = newController()
        controller.onAppHidden()
        val before = model.progressRefreshes
        waitMs(60_000)
        assertEquals(before, model.progressRefreshes)
        assertTrue("the countdown is not running", controller.controlsVisible)
        controller.onAppVisible()
        waitMs(200)
        assertTrue(model.progressRefreshes > before)
        assertFalse("hidden at once, the idle time is long over", controller.controlsVisible)
    }

    @Test
    fun `showing the app twice runs one loop`() = runTest {
        val controller = newController()
        controller.onAppVisible()
        controller.onAppVisible()
        val before = model.progressRefreshes
        waitMs(1_000)
        // 100 ms apart: about ten refreshes in a second, not twenty.
        assertTrue(model.progressRefreshes - before <= 11)
    }

    @Test
    fun `progress is only refreshed while the controls are visible`() = runTest {
        val controller = newController()
        waitMs(1_000)
        assertTrue(model.progressRefreshes > 0)
        controller.tap(500f, 1000f, 500f) // hidden
        val before = model.progressRefreshes
        waitMs(1_000)
        assertTrue(model.progressRefreshes == before)
    }
}
