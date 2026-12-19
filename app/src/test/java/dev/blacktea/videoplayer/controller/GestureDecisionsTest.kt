package dev.blacktea.videoplayer.controller

import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

class GestureDecisionsTest {
    private val model = FakePlayerModel().apply {
        durationMs = 3_600_000L
        positionMs = 600_000L
    }
    private val width = 2000f
    private val height = 1000f

    private fun TestScope.newController() = PlayerController(model, backgroundScope, clock = { 0L })

    /** A tap that goes down at ([x], [y]) and comes up there at [upMs], with the given double tap limits. */
    private fun PlayerController.tapAt(
        x: Float,
        y: Float,
        upMs: Long,
        timeoutMs: Long = DOUBLE_TAP_TIMEOUT_MS,
        slop: Float = DOUBLE_TAP_SLOP,
    ): Boolean = taps.onPictureTapped(x, y, x, upMs, width, height, timeoutMs, slop)

    @Test
    fun `a swipe may not start inside the system gesture strips`() = runTest {
        val controller = newController()
        assertFalse(controller.scrubber.canStartSwipeSeek(79f, width, 80f, 60f))
        assertFalse(controller.scrubber.canStartSwipeSeek(width - 59f, width, 80f, 60f))
        assertTrue(controller.scrubber.canStartSwipeSeek(80f, width, 80f, 60f))
        assertTrue(controller.scrubber.canStartSwipeSeek(width - 60f, width, 80f, 60f))
        assertTrue(controller.scrubber.canStartSwipeSeek(width / 2, width, 80f, 60f))
    }

    @Test
    fun `with no gesture strips a swipe may start at the very edge`() = runTest {
        val controller = newController()
        assertTrue(controller.scrubber.canStartSwipeSeek(0f, width, 0f, 0f))
        assertTrue(controller.scrubber.canStartSwipeSeek(width, width, 0f, 0f))
    }

    @Test
    fun `a swipe may not start while zoomed in`() = runTest {
        val controller = newController()
        controller.zoom.onGesture(width / 2, height / 2, 0f, 0f, 2f, width, height)
        assertFalse(controller.scrubber.canStartSwipeSeek(width / 2, width, 0f, 0f))
    }

    @Test
    fun `a drag is judged by its direction once it passes the touch slop`() = runTest {
        val controller = newController()
        assertEquals(SwipeVerdict.Undecided, controller.scrubber.swipeVerdict(5f, 5f, 20f))
        assertEquals(SwipeVerdict.Seek, controller.scrubber.swipeVerdict(30f, 10f, 20f))
        assertEquals(SwipeVerdict.Seek, controller.scrubber.swipeVerdict(-30f, 10f, 20f))
        assertEquals(SwipeVerdict.Reject, controller.scrubber.swipeVerdict(10f, 30f, 20f))
        assertEquals(SwipeVerdict.Reject, controller.scrubber.swipeVerdict(20f, 20f, 20f))
    }

    @Test
    fun `holding starts only in the right half`() = runTest {
        val controller = newController()
        assertFalse(controller.hold.canStart(width / 2 - 1f, width))
        assertTrue(controller.hold.canStart(width / 2, width))
    }

    @Test
    fun `two close taps make a double tap and the first one is not`() = runTest {
        val controller = newController()
        assertFalse(controller.tapAt(1000f, 500f, 1_000L))
        assertTrue(controller.tapAt(1010f, 505f, 1_200L))
    }

    @Test
    fun `the double tap limits are the ones the view passes`() = runTest {
        val controller = newController()
        // A device with a slower double tap and a larger slop: 400 ms and 150 px apart still pair up.
        controller.tapAt(1000f, 500f, 1_000L, timeoutMs = 500L, slop = 200f)
        assertTrue(controller.tapAt(1150f, 500f, 1_400L, timeoutMs = 500L, slop = 200f))
    }

    @Test
    fun `a tap in a skip zone waits a little longer than the double tap timeout`() = runTest {
        val controller = newController()
        controller.tapAt(1900f, 500f, 1_000L, timeoutMs = 500L)
        assertTrue(controller.controlsVisible)
        advanceTimeBy(500)
        runCurrent()
        assertTrue("a second tap may still come", controller.controlsVisible)
        advanceTimeBy(100)
        runCurrent()
        assertFalse(controller.controlsVisible)
    }

    @Test
    fun `a second tap too late or too far away is a new first tap`() = runTest {
        val controller = newController()
        assertFalse(controller.tapAt(1000f, 500f, 1_000L))
        assertFalse(controller.tapAt(1000f, 500f, 1_301L))
        assertFalse(controller.tapAt(1150f, 500f, 1_400L))
    }

    @Test
    fun `a double tap uses up the pair so a third tap starts over`() = runTest {
        val controller = newController()
        controller.tapAt(1000f, 500f, 1_000L)
        assertTrue(controller.tapAt(1000f, 500f, 1_100L))
        assertFalse(controller.tapAt(1000f, 500f, 1_200L))
    }

    @Test
    fun `a double tap in a skip zone skips`() = runTest {
        val controller = newController()
        controller.tapAt(1900f, 500f, 1_000L)
        assertTrue(controller.tapAt(1900f, 500f, 1_100L))
        assertNotNull(controller.taps.skipFlash)
        assertTrue(controller.taps.skipFlash!!.forward)
    }
}
