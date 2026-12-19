package dev.blacktea.videoplayer.controller

import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

class HoldSpeedTest {
    private val model = FakePlayerModel()

    private fun TestScope.newController() = PlayerController(model, backgroundScope, clock = { 0L })

    @Test
    fun `holding starts at 2x`() = runTest {
        val controller = newController()
        controller.hold.onStarted()
        assertEquals(2f, controller.hold.speed)
        assertEquals(2f, model.playbackSpeed)
    }

    @Test
    fun `dragging right raises the speed in steps of 0 point 1`() = runTest {
        val controller = newController()
        controller.hold.onStarted()
        controller.hold.onDragged(0.03f) // a tenth of the range: 2.2x
        assertEquals(2.2f, controller.hold.speed)
        controller.hold.onDragged(0.15f) // half the range: 3x
        assertEquals(3f, controller.hold.speed)
        assertEquals(3f, model.playbackSpeed)
    }

    @Test
    fun `speed is limited to between 2x and 4x`() = runTest {
        val controller = newController()
        controller.hold.onStarted()
        controller.hold.onDragged(5f)
        assertEquals(4f, controller.hold.speed)
        controller.hold.onDragged(-5f)
        assertEquals(2f, controller.hold.speed)
    }

    @Test
    fun `releasing returns to the earlier speed`() = runTest {
        model.playbackSpeed = 1.5f
        val controller = newController()
        controller.hold.onStarted()
        controller.hold.onDragged(0.3f)
        controller.hold.onEnded()
        assertNull(controller.hold.speed)
        assertEquals(1.5f, model.playbackSpeed)
    }

    @Test
    fun `a paused video plays while held and pauses again after`() = runTest {
        model.isPlaying = false
        val controller = newController()
        controller.hold.onStarted()
        assertEquals(true, model.isPlaying)
        controller.hold.onEnded()
        assertEquals(false, model.isPlaying)
    }

    @Test
    fun `a playing video keeps playing after the hold`() = runTest {
        val controller = newController()
        controller.hold.onStarted()
        controller.hold.onEnded()
        assertEquals(true, model.isPlaying)
        assertEquals(0, model.pauses)
    }

    @Test
    fun `dragging without a hold does nothing`() = runTest {
        val controller = newController()
        controller.hold.onDragged(0.2f)
        assertNull(controller.hold.speed)
        assertEquals(1f, model.playbackSpeed)
    }
}
