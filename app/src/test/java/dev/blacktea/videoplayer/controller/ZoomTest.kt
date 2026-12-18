package dev.blacktea.videoplayer.controller

import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomTest {
    private val model = FakePlayerModel()

    // A portrait phone screen.
    private val width = 1080f
    private val height = 2400f

    private fun TestScope.newController() = PlayerController(model, backgroundScope, clock = { 0L })

    private fun PlayerController.pinch(zoomChange: Float, x: Float = width / 2, y: Float = height / 2) =
        onZoomGesture(x, y, 0f, 0f, zoomChange, width, height)

    @Test
    fun `starts unzoomed`() = runTest {
        val controller = newController()
        assertEquals(1f, controller.zoom)
        assertEquals(0f, controller.panX)
        assertEquals(0f, controller.panY)
    }

    @Test
    fun `pinching at the center zooms without moving the picture`() = runTest {
        val controller = newController()
        controller.pinch(2f)
        assertEquals(2f, controller.zoom, 0.001f)
        assertEquals(0f, controller.panX, 0.001f)
        assertEquals(0f, controller.panY, 0.001f)
    }

    @Test
    fun `the point under the fingers stays put`() = runTest {
        val controller = newController()
        controller.pinch(2f, x = 270f, y = 600f)
        // A point at p moves to center + zoom * (p - center) + pan, so p = 270,600 must map to itself.
        val screenX = width / 2 + controller.zoom * (270f - width / 2) + controller.panX
        val screenY = height / 2 + controller.zoom * (600f - height / 2) + controller.panY
        assertEquals(270f, screenX, 0.01f)
        assertEquals(600f, screenY, 0.01f)
    }

    @Test
    fun `zoom is limited to between 1x and 8x`() = runTest {
        val controller = newController()
        controller.pinch(100f)
        assertEquals(8f, controller.zoom, 0.001f)
        controller.pinch(0.001f)
        assertEquals(1f, controller.zoom, 0.001f)
    }

    @Test
    fun `zooming fully out puts the picture back in the middle`() = runTest {
        val controller = newController()
        controller.pinch(3f, x = 100f, y = 200f)
        controller.pinch(0.1f, x = 100f, y = 200f)
        assertEquals(1f, controller.zoom, 0.001f)
        assertEquals(0f, controller.panX, 0.001f)
        assertEquals(0f, controller.panY, 0.001f)
    }

    @Test
    fun `dragging cannot move the picture past its edges`() = runTest {
        val controller = newController()
        controller.pinch(2f)
        controller.onZoomGesture(width / 2, height / 2, 5_000f, -5_000f, 1f, width, height)
        // At 2x the picture is one extra half-screen wider and taller on each side.
        assertEquals(width / 2, controller.panX, 0.001f)
        assertEquals(-height / 2, controller.panY, 0.001f)
    }

    @Test
    fun `dragging does nothing when not zoomed in`() = runTest {
        val controller = newController()
        controller.onZoomGesture(width / 2, height / 2, 300f, 300f, 1f, width, height)
        assertEquals(0f, controller.panX, 0.001f)
        assertEquals(0f, controller.panY, 0.001f)
    }

    @Test
    fun `double tap fills a portrait screen with a wide video`() = runTest {
        model.videoAspectRatio = 16f / 9f
        val controller = newController()
        controller.onZoomDoubleTapped(width, height)
        // The video is as wide as the screen but only 608 pixels tall; it must grow to 2400.
        assertEquals(height / (width / (16f / 9f)), controller.zoom, 0.01f)
        assertEquals(0f, controller.panX, 0.001f)
        assertEquals(0f, controller.panY, 0.001f)
    }

    @Test
    fun `double tap fills a wide screen with a wide video`() = runTest {
        model.videoAspectRatio = 16f / 9f
        val controller = newController()
        controller.onZoomDoubleTapped(2400f, 1080f)
        // The screen is wider (2.22) than the video (1.78), so the video grows until its width fits.
        assertEquals((2400f / 1080f) / (16f / 9f), controller.zoom, 0.01f)
    }

    @Test
    fun `double tap again goes back to the normal view`() = runTest {
        val controller = newController()
        controller.onZoomDoubleTapped(width, height)
        controller.onZoomDoubleTapped(width, height)
        assertEquals(1f, controller.zoom)
        assertEquals(0f, controller.panX)
    }

    @Test
    fun `double tap does nothing before the video size is known`() = runTest {
        model.videoAspectRatio = null
        val controller = newController()
        controller.onZoomDoubleTapped(width, height)
        assertEquals(1f, controller.zoom)
    }
}
