package dev.blacktea.videoplayer.controller

import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

class SwipeSeekTest {
    private val model = FakePlayerModel().apply {
        durationMs = 3_600_000L // one hour
        positionMs = 600_000L
    }

    private fun TestScope.newController() = PlayerController(model, backgroundScope, clock = { 0L })

    @Test
    fun `a full screen swipe moves a fixed minute, however long the video is`() = runTest {
        val controller = newController()
        controller.onSwipeSeekStarted()
        controller.onSwipeSeekDragged(1f)
        assertEquals(660_000L, model.seeks.last())
        assertEquals(60_000L, controller.swipeSeekDeltaMs)
    }

    @Test
    fun `swiping left seeks back`() = runTest {
        val controller = newController()
        controller.onSwipeSeekStarted()
        controller.onSwipeSeekDragged(-0.5f)
        assertEquals(570_000L, model.seeks.last())
        assertEquals(-30_000L, controller.swipeSeekDeltaMs)
    }

    @Test
    fun `the position stays within the video`() = runTest {
        val controller = newController()
        controller.onSwipeSeekStarted()
        controller.onSwipeSeekDragged(-100f)
        assertEquals(0L, model.seeks.last())
        controller.onSwipeSeekDragged(1000f)
        assertEquals(3_600_000L, model.seeks.last())
    }

    @Test
    fun `swiping pauses like the seek bar and the video carries on after`() = runTest {
        val controller = newController()
        controller.onSwipeSeekStarted()
        assertTrue(controller.scrubbing)
        assertFalse(model.isPlaying)
        controller.onSwipeSeekDragged(0.5f)
        controller.onSwipeSeekEnded()
        assertFalse(controller.scrubbing)
        assertNull(controller.swipeSeekDeltaMs)
        assertTrue(model.isPlaying)
        assertEquals(630_000L, model.seeks.last())
    }

    @Test
    fun `a swipe seeks frame-exact so the picture does not jump on release`() = runTest {
        val controller = newController()
        controller.onSwipeSeekStarted()
        assertTrue(model.lastScrubWasExact)
        controller.onSwipeSeekEnded()
        controller.onScrubStarted()
        assertFalse(model.lastScrubWasExact)
    }

    @Test
    fun `dragging without a swipe does nothing`() = runTest {
        val controller = newController()
        controller.onSwipeSeekDragged(0.5f)
        controller.onSwipeSeekEnded()
        assertTrue(model.seeks.isEmpty())
        assertNull(controller.swipeSeekDeltaMs)
    }
}
