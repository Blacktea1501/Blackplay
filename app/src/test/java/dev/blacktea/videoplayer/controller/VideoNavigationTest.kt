package dev.blacktea.videoplayer.controller

import dev.blacktea.videoplayer.model.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

/** The previous and next video buttons, moving through the library list. */
class VideoNavigationTest {
    private val model = FakePlayerModel()
    private val videos = (1L..3L).map { video(it) }

    private fun video(id: Long) = VideoItem(id, "Video $id", 60_000, 1_000, id, 1920, 1080, "Movies")

    private var now = 0L

    private fun TestScope.newController() = PlayerController(model, backgroundScope, clock = { now }, playlist = { videos })

    @Test
    fun `next opens the video after the open one`() = runTest {
        val controller = newController()
        model.videoId = 1
        controller.onNextClicked()
        assertEquals(listOf(2L), model.openedVideoIds)
    }

    @Test
    fun `next on the last video does nothing`() = runTest {
        val controller = newController()
        model.videoId = 3
        assertFalse(controller.hasNextVideo)
        controller.onNextClicked()
        assertTrue(model.openedVideoIds.isEmpty())
    }

    @Test
    fun `next is available while a later video exists`() = runTest {
        val controller = newController()
        model.videoId = 2
        assertTrue(controller.hasNextVideo)
    }

    @Test
    fun `next does nothing for a video that is not in the list`() = runTest {
        val controller = newController()
        model.videoId = null
        assertFalse(controller.hasNextVideo)
        controller.onNextClicked()
        model.videoId = 99
        controller.onNextClicked()
        assertTrue(model.openedVideoIds.isEmpty())
    }

    @Test
    fun `one press of previous restarts the video, however long it played`() = runTest {
        val controller = newController()
        model.videoId = 2
        model.positionMs = 50_000
        controller.onPreviousClicked()
        assertEquals(listOf(0L), model.seeks)
        assertTrue(model.openedVideoIds.isEmpty())
    }

    @Test
    fun `a second press right after goes to the video before`() = runTest {
        val controller = newController()
        model.videoId = 2
        controller.onPreviousClicked()
        now = 300
        controller.onPreviousClicked()
        assertEquals(listOf(1L), model.openedVideoIds)
    }

    @Test
    fun `two slow presses restart twice`() = runTest {
        val controller = newController()
        model.videoId = 2
        controller.onPreviousClicked()
        now = 401
        controller.onPreviousClicked()
        assertEquals(listOf(0L, 0L), model.seeks)
        assertTrue(model.openedVideoIds.isEmpty())
    }

    @Test
    fun `a third quick press restarts the new video instead of going further back`() = runTest {
        val controller = newController()
        model.videoId = 3
        controller.onPreviousClicked()
        now = 200
        controller.onPreviousClicked()
        now = 400
        controller.onPreviousClicked()
        assertEquals(listOf(2L), model.openedVideoIds)
        assertEquals(listOf(0L, 0L), model.seeks)
    }

    @Test
    fun `a double press on the first video restarts it again`() = runTest {
        val controller = newController()
        model.videoId = 1
        controller.onPreviousClicked()
        now = 200
        controller.onPreviousClicked()
        assertEquals(listOf(0L, 0L), model.seeks)
        assertTrue(model.openedVideoIds.isEmpty())
    }

    @Test
    fun `a double press on a video that is not in the list restarts it again`() = runTest {
        val controller = newController()
        model.videoId = null
        controller.onPreviousClicked()
        now = 200
        controller.onPreviousClicked()
        assertEquals(listOf(0L, 0L), model.seeks)
    }

    @Test
    fun `a new video starts with the zoom reset and the library closed`() = runTest {
        val controller = newController()
        model.videoId = 1
        controller.onZoomDoubleTapped(1000f, 2000f)
        controller.onLibraryClicked()
        controller.onNextClicked()
        assertEquals(1f, controller.zoom)
        assertFalse(controller.libraryRequested)
    }
}
