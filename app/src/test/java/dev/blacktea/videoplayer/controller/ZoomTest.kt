package dev.blacktea.videoplayer.controller

import dev.blacktea.videoplayer.model.MemoryPlayerSettings
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

class ZoomTest {
    private val model = FakePlayerModel()
    private val settings = MemoryPlayerSettings()

    // A portrait phone screen.
    private val width = 1080f
    private val height = 2400f

    private fun TestScope.newController() = PlayerController(model, backgroundScope, settings, clock = { 0L })

    private fun PlayerController.pinch(zoomChange: Float, x: Float = width / 2, y: Float = height / 2) =
        zoom.onGesture(x, y, 0f, 0f, zoomChange, width, height)

    @Test
    fun `starts unzoomed`() = runTest {
        val controller = newController()
        assertEquals(1f, controller.zoom.scale)
        assertEquals(0f, controller.zoom.panX)
        assertEquals(0f, controller.zoom.panY)
    }

    @Test
    fun `pinching at the center zooms without moving the picture`() = runTest {
        val controller = newController()
        controller.pinch(2f)
        assertEquals(2f, controller.zoom.scale, 0.001f)
        assertEquals(0f, controller.zoom.panX, 0.001f)
        assertEquals(0f, controller.zoom.panY, 0.001f)
    }

    @Test
    fun `the point under the fingers stays put`() = runTest {
        val controller = newController()
        controller.pinch(2f, x = 270f, y = 600f)
        // A point at p moves to center + zoom * (p - center) + pan, so p = 270,600 must map to itself.
        val screenX = width / 2 + controller.zoom.scale * (270f - width / 2) + controller.zoom.panX
        val screenY = height / 2 + controller.zoom.scale * (600f - height / 2) + controller.zoom.panY
        assertEquals(270f, screenX, 0.01f)
        assertEquals(600f, screenY, 0.01f)
    }

    @Test
    fun `zoom is limited to between 1x and 8x`() = runTest {
        val controller = newController()
        controller.pinch(100f)
        assertEquals(8f, controller.zoom.scale, 0.001f)
        controller.pinch(0.001f)
        assertEquals(1f, controller.zoom.scale, 0.001f)
    }

    @Test
    fun `zooming fully out puts the picture back in the middle`() = runTest {
        val controller = newController()
        controller.pinch(3f, x = 100f, y = 200f)
        controller.pinch(0.1f, x = 100f, y = 200f)
        assertEquals(1f, controller.zoom.scale, 0.001f)
        assertEquals(0f, controller.zoom.panX, 0.001f)
        assertEquals(0f, controller.zoom.panY, 0.001f)
    }

    @Test
    fun `dragging cannot move the picture past its edges`() = runTest {
        val controller = newController()
        controller.pinch(2f)
        controller.zoom.onGesture(width / 2, height / 2, 5_000f, -5_000f, 1f, width, height)
        // At 2x the picture is one extra half-screen wider and taller on each side.
        assertEquals(width / 2, controller.zoom.panX, 0.001f)
        assertEquals(-height / 2, controller.zoom.panY, 0.001f)
    }

    @Test
    fun `dragging does nothing when not zoomed in`() = runTest {
        val controller = newController()
        controller.zoom.onGesture(width / 2, height / 2, 300f, 300f, 1f, width, height)
        assertEquals(0f, controller.zoom.panX, 0.001f)
        assertEquals(0f, controller.zoom.panY, 0.001f)
    }

    @Test
    fun `double tap on the right skips forward by the skip time`() = runTest {
        settings.skipSeconds = 15
        model.videoAspectRatio = 16f / 9f
        val controller = newController()
        controller.doubleTap(width * 0.9f, width, height)
        assertEquals(listOf(15_000L), model.skips)
        assertEquals(1f, controller.zoom.scale, 0.001f)
    }

    @Test
    fun `double tap on the left skips back by the skip time`() = runTest {
        settings.skipSeconds = 5
        val controller = newController()
        controller.doubleTap(width * 0.1f, width, height)
        assertEquals(listOf(-5_000L), model.skips)
    }

    @Test
    fun `double tap in the middle still zooms and does not skip`() = runTest {
        model.videoAspectRatio = 16f / 9f
        val controller = newController()
        controller.doubleTap(width / 2, width, height)
        assertTrue(model.skips.isEmpty())
        assertTrue(controller.zoom.scale > 1f)
        controller.doubleTap(width / 2, width, height)
        assertEquals(1f, controller.zoom.scale, 0.001f)
    }

    @Test
    fun `hidden controls never show when a double tap skips`() = runTest {
        val controller = newController()
        controller.tap(width / 2, width, height) // a tap in the middle hides them at once
        assertFalse(controller.controlsVisible)
        // A double tap on the right: the first tap waits, so the controls do not flash up.
        val x = width * 0.9f
        controller.taps.onPictureTapped(x, height / 2, x, 1_000L, width, height, DOUBLE_TAP_TIMEOUT_MS, DOUBLE_TAP_SLOP)
        assertFalse(controller.controlsVisible)
        assertTrue(controller.taps.onPictureTapped(x, height / 2, x, 1_100L, width, height, DOUBLE_TAP_TIMEOUT_MS, DOUBLE_TAP_SLOP))
        advanceTimeBy(1_000)
        assertFalse(controller.controlsVisible)
        assertEquals(1, model.skips.size)
    }

    @Test
    fun `shown controls never hide when a double tap skips`() = runTest {
        val controller = newController()
        val x = width * 0.1f
        controller.taps.onPictureTapped(x, height / 2, x, 1_000L, width, height, DOUBLE_TAP_TIMEOUT_MS, DOUBLE_TAP_SLOP)
        assertTrue(controller.controlsVisible)
        assertTrue(controller.taps.onPictureTapped(x, height / 2, x, 1_100L, width, height, DOUBLE_TAP_TIMEOUT_MS, DOUBLE_TAP_SLOP))
        advanceTimeBy(1_000)
        assertTrue(controller.controlsVisible)
    }

    @Test
    fun `a single tap in a skip zone toggles the controls after a short wait`() = runTest {
        val controller = newController()
        controller.tap(width * 0.9f, width, height)
        assertTrue(controller.controlsVisible)
        advanceTimeBy(1_000)
        assertFalse(controller.controlsVisible)
    }

    @Test
    fun `a single tap in the middle toggles the controls at once`() = runTest {
        val controller = newController()
        controller.tap(width / 2, width, height)
        assertFalse(controller.controlsVisible)
    }

    @Test
    fun `a double tap in the middle leaves the controls as they were`() = runTest {
        val controller = newController()
        controller.doubleTap(width / 2, width, height)
        assertTrue(controller.controlsVisible)
        assertTrue(controller.zoom.scale > 1f)
    }

    @Test
    fun `a skip by double tap shows its label for a moment`() = runTest {
        settings.skipSeconds = 10
        val controller = newController()
        controller.doubleTap(width * 0.9f, width, height)
        assertTrue(controller.taps.skipFlash!!.forward)
        assertEquals(10, controller.taps.skipFlash!!.seconds)
        advanceTimeBy(1_000)
        assertNull(controller.taps.skipFlash)
    }

    @Test
    fun `double tap fills a portrait screen with a wide video`() = runTest {
        model.videoAspectRatio = 16f / 9f
        val controller = newController()
        controller.doubleTap(width / 2, width, height)
        // The video is as wide as the screen but only 608 pixels tall; it must grow to 2400.
        assertEquals(height / (width / (16f / 9f)), controller.zoom.scale, 0.01f)
        assertEquals(0f, controller.zoom.panX, 0.001f)
        assertEquals(0f, controller.zoom.panY, 0.001f)
    }

    @Test
    fun `double tap fills a wide screen with a wide video`() = runTest {
        model.videoAspectRatio = 16f / 9f
        val controller = newController()
        controller.doubleTap(1200f, 2400f, 1080f)
        // The screen is wider (2.22) than the video (1.78), so the video grows until its width fits.
        assertEquals((2400f / 1080f) / (16f / 9f), controller.zoom.scale, 0.01f)
    }

    @Test
    fun `double tap again goes back to the normal view`() = runTest {
        val controller = newController()
        controller.doubleTap(width / 2, width, height)
        controller.doubleTap(width / 2, width, height)
        assertEquals(1f, controller.zoom.scale)
        assertEquals(0f, controller.zoom.panX)
    }

    @Test
    fun `double tap does nothing before the video size is known`() = runTest {
        model.videoAspectRatio = null
        val controller = newController()
        controller.doubleTap(width / 2, width, height)
        assertEquals(1f, controller.zoom.scale)
    }
}
