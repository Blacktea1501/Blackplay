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
    fun `a video tapped in the library opens it`() = runTest {
        val controller = newController()
        model.videoId = 1
        controller.onLibraryClicked()
        controller.onLibraryVideoChosen(videos[2])
        assertEquals(listOf(3L), model.openedVideoIds)
        assertFalse(controller.libraryVisible)
    }

    @Test
    fun `tapping the open video in the library only closes it, and the video carries on`() = runTest {
        val controller = newController()
        model.videoId = 2
        model.isPlaying = true
        controller.onLibraryClicked()
        controller.onLibraryVideoChosen(videos[1])
        assertTrue(model.openedVideoIds.isEmpty())
        assertFalse(controller.libraryVisible)
        assertTrue(model.isPlaying)
    }

    @Test
    fun `tapping the open video in the library tries it again when it failed to play`() = runTest {
        val controller = newController()
        model.videoId = 2
        model.playbackError = PlaybackError.UNREADABLE
        controller.onLibraryClicked()
        controller.onLibraryVideoChosen(videos[1])
        assertEquals(listOf(2L), model.openedVideoIds)
    }

    @Test
    fun `a new video starts with the zoom reset and the library closed`() = runTest {
        val controller = newController()
        model.videoId = 1
        controller.doubleTap(500f, 1000f, 2000f)
        controller.onLibraryClicked()
        controller.onNextClicked()
        assertEquals(1f, controller.zoom.scale)
        assertFalse(controller.libraryRequested)
    }
}

/** What the player does when videos are deleted from the library. */
class VideosRemovedTest {
    private val model = FakePlayerModel()

    private fun TestScope.newController() = PlayerController(model, backgroundScope, clock = { 0L }, playlist = { emptyList() })

    @Test
    fun `the open video closes when it was trashed`() = runTest {
        val controller = newController()
        model.videoId = 2
        controller.onVideosRemoved(setOf(1L, 2L))
        assertFalse(model.hasVideo)
    }

    @Test
    fun `the open video stays when another one was trashed`() = runTest {
        val controller = newController()
        model.videoId = 3
        controller.onVideosRemoved(setOf(1L, 2L))
        assertTrue(model.hasVideo)
    }
}

/** The player's Share button. The link itself needs Android, so only the rules around it are tested. */
class ShareVideoTest {
    private val model = FakePlayerModel()

    private fun TestScope.newController() = PlayerController(model, backgroundScope, clock = { 0L }, playlist = { emptyList() })

    @Test
    fun `sharing pauses a playing video and asks for the share sheet`() = runTest {
        val controller = newController()
        model.isPlaying = true
        controller.onShareClicked()
        assertTrue(controller.shareRequested)
        assertFalse(model.isPlaying)
    }

    @Test
    fun `sharing a paused video leaves it paused`() = runTest {
        val controller = newController()
        model.isPlaying = false
        controller.onShareClicked()
        assertTrue(controller.shareRequested)
        assertFalse(model.isPlaying)
        assertEquals(0, model.plays)
    }

    @Test
    fun `sharing does nothing without an open video`() = runTest {
        val controller = newController()
        model.hasVideo = false
        controller.onShareClicked()
        assertFalse(controller.shareRequested)
    }

    @Test
    fun `no link is offered once the share sheet is open`() = runTest {
        val controller = newController()
        controller.onShareClicked()
        controller.onShareLaunched()
        assertFalse(controller.shareRequested)
        assertNull(controller.shareUri)
    }
}
