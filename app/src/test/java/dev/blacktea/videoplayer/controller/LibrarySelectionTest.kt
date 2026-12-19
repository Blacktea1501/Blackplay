package dev.blacktea.videoplayer.controller

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import dev.blacktea.videoplayer.model.VideoItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

/** Picking videos in the library, and moving or deleting them. */
@OptIn(ExperimentalCoroutinesApi::class)
class LibrarySelectionTest {
    private fun video(id: Long, title: String, folder: String, path: String) =
        VideoItem(id, title, 60_000, 1_000, id, 1920, 1080, folder, path)

    private val sample = listOf(
        video(1, "Holiday", "Camera", "DCIM/Camera/"),
        video(2, "Bunny", "Movies", "Movies/"),
        video(3, "Alpha", "Movies", "Movies/"),
        video(4, "Trip", "Holiday", "Download/Holiday/"),
        video(5, "Clip", "Trips", "Movies/Trips/"),
    )

    private fun TestScope.newController(
        videos: List<VideoItem> = sample,
        canManage: Boolean = true,
    ): Pair<LibraryController, FakeVideoLibrary> {
        val fake = FakeVideoLibrary(videos).also { it.canManage = canManage }
        val controller = LibraryController(fake, backgroundScope)
        controller.onAccessChecked(true)
        runCurrent()
        return controller to fake
    }

    @Test
    fun `nothing is picked at first`() = runTest {
        val [controller, _] = newController()
        assertFalse(controller.selecting)
        assertTrue(controller.selectedVideos.isEmpty())
    }

    @Test
    fun `holding a video starts picking with it`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[1].id)
        assertTrue(controller.selecting)
        assertEquals(setOf(2L), controller.selectedIds)
    }

    @Test
    fun `dragging over videos picks each of them`() = runTest {
        val [controller, _] = newController()
        controller.onFolderOpened("Movies")
        controller.onVideoHeld(2)
        controller.onVideoHeld(3)
        assertEquals(setOf(2L, 3L), controller.selectedIds)
    }

    @Test
    fun `dragging back over a picked video keeps it picked`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(2)
        controller.onVideoHeld(3)
        controller.onVideoHeld(2)
        assertEquals(setOf(2L, 3L), controller.selectedIds)
    }

    @Test
    fun `holding something that is not a listed video picks nothing`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(99)
        assertFalse(controller.selecting)
    }

    @Test
    fun `picking is offered only where Android allows changes`() = runTest {
        assertTrue(newController().first.canSelect)
        assertFalse(newController(canManage = false).first.canSelect)
    }

    @Test
    fun `a tap while picking adds and removes videos instead of playing`() = runTest {
        val [controller, _] = newController()
        val played = mutableListOf<VideoItem>()
        controller.onVideoChosen = { played += it }
        controller.onVideoHeld(sample[1].id)
        controller.onVideoClicked(sample[2])
        assertEquals(setOf(2L, 3L), controller.selectedIds)
        controller.onVideoClicked(sample[2])
        assertEquals(setOf(2L), controller.selectedIds)
        assertTrue(played.isEmpty())
    }

    @Test
    fun `a tap while not picking plays the video`() = runTest {
        val [controller, _] = newController()
        val played = mutableListOf<VideoItem>()
        controller.onVideoChosen = { played += it }
        controller.onVideoClicked(sample[0])
        assertEquals(listOf(sample[0]), played)
        assertFalse(controller.selecting)
    }

    @Test
    fun `unticking the last video ends picking`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[1].id)
        controller.onVideoClicked(sample[1])
        assertFalse(controller.selecting)
    }

    @Test
    fun `holding a video does nothing where Android does not allow changes`() = runTest {
        val [controller, _] = newController(canManage = false)
        controller.onVideoHeld(sample[1].id)
        assertFalse(controller.selecting)
    }

    @Test
    fun `select all picks the listed videos, and a second tap picks none`() = runTest {
        val [controller, _] = newController()
        controller.onFolderOpened("Movies")
        controller.onVideoHeld(sample[1].id)
        assertFalse(controller.allSelected)
        controller.onSelectAllClicked()
        assertEquals(setOf(2L, 3L), controller.selectedIds)
        assertTrue(controller.allSelected)
        controller.onSelectAllClicked()
        assertFalse(controller.selecting)
    }

    @Test
    fun `clearing the selection stops picking`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[1].id)
        controller.onSelectionCleared()
        assertFalse(controller.selecting)
    }

    @Test
    fun `opening or closing a folder clears the selection`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[1].id)
        controller.onFolderOpened("Camera")
        assertFalse(controller.selecting)
        controller.onVideoHeld(sample[0].id)
        controller.onFolderClosed()
        assertFalse(controller.selecting)
    }

    @Test
    fun `reading the list again drops picked videos that are gone`() = runTest {
        val [controller, fake] = newController()
        controller.onVideoHeld(sample[1].id)
        controller.onVideoClicked(sample[2])
        fake.videos = sample.filter { it.id != 2L }
        controller.refresh()
        runCurrent()
        assertEquals(setOf(3L), controller.selectedIds)
    }

    @Test
    fun `move destinations are every folder the picked videos are not all in`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[0].id)
        assertEquals(setOf("Movies", "Trips", "Holiday"), controller.moveDestinations.map { it.name }.toSet())
    }

    @Test
    fun `a folder Android refuses for videos moves them to the same name under Movies`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[1].id)
        // Holiday is under Download, which Android refuses for videos.
        val holiday = controller.moveDestinations.first { it.name == "Holiday" }
        assertEquals(DestinationDetails(1, "Movies/Holiday"), controller.destinationDetails(holiday))
        controller.onMoveDestinationChosen(holiday)
        assertEquals(LibraryRequest.Move(listOf(sample[1]), "Movies/Holiday/", "Holiday"), controller.request)
    }

    @Test
    fun `an allowed folder shows only its video count`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[0].id)
        assertEquals(DestinationDetails(2, null), controller.destinationDetails(controller.moveDestinations.first { it.name == "Movies" }))
    }

    @Test
    fun `a folder is no destination when every picked video is in it already`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[1].id)
        controller.onVideoClicked(sample[2])
        assertFalse("Movies" in controller.moveDestinations.map { it.name })
        controller.onVideoClicked(sample[0])
        assertTrue("Movies" in controller.moveDestinations.map { it.name })
    }

    @Test
    fun `the new folder name loses characters Android does not allow`() = runTest {
        val [controller, _] = newController()
        controller.newFolderState.setTextAndPlaceCursorAtEnd("  Trip: 2026 /  \"best\"?  ")
        assertEquals("Trip 2026 best", controller.newFolderName)
        assertTrue(controller.canCreateFolder)
    }

    @Test
    fun `a name of only illegal characters or dots cannot make a folder`() = runTest {
        val [controller, _] = newController()
        controller.newFolderState.setTextAndPlaceCursorAtEnd("*?:")
        assertFalse(controller.canCreateFolder)
        controller.newFolderState.setTextAndPlaceCursorAtEnd("...")
        assertFalse(controller.canCreateFolder)
        controller.newFolderState.setTextAndPlaceCursorAtEnd("   ")
        assertFalse(controller.canCreateFolder)
    }

    @Test
    fun `a long folder name is cut`() = runTest {
        val [controller, _] = newController()
        controller.newFolderState.setTextAndPlaceCursorAtEnd("a".repeat(200))
        assertEquals(60, controller.newFolderName.length)
    }

    @Test
    fun `the move button opens the dialog with an empty name`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[0].id)
        controller.newFolderState.setTextAndPlaceCursorAtEnd("old")
        controller.onMoveClicked()
        assertTrue(controller.moveDialogVisible)
        assertEquals("", controller.newFolderName)
        controller.onMoveDialogDismissed()
        assertFalse(controller.moveDialogVisible)
    }

    @Test
    fun `the move button does nothing when nothing is picked`() = runTest {
        val [controller, _] = newController()
        controller.onMoveClicked()
        assertFalse(controller.moveDialogVisible)
    }

    @Test
    fun `choosing a folder asks Android for write access`() = runTest {
        val [controller, fake] = newController()
        controller.onVideoHeld(sample[0].id)
        controller.onMoveClicked()
        val target = controller.moveDestinations.first { it.name == "Movies" }
        controller.onMoveDestinationChosen(target)
        assertFalse(controller.moveDialogVisible)
        assertEquals(LibraryRequest.Move(listOf(sample[0]), "Movies/", "Movies"), controller.request)
        controller.requestSender()
        assertEquals(listOf(listOf(1L)), fake.writeRequests)
    }

    @Test
    fun `a new folder is made under Movies`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[0].id)
        controller.newFolderState.setTextAndPlaceCursorAtEnd("Trip 2026")
        controller.onNewFolderConfirmed()
        assertEquals(LibraryRequest.Move(listOf(sample[0]), "Movies/Trip 2026/", "Trip 2026"), controller.request)
    }

    @Test
    fun `a typed name that matches a folder uses that folder`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[0].id)
        controller.newFolderState.setTextAndPlaceCursorAtEnd("trips")
        controller.onNewFolderConfirmed()
        assertEquals(LibraryRequest.Move(listOf(sample[0]), "Movies/Trips/", "Trips"), controller.request)
    }

    @Test
    fun `an empty name makes no folder`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[0].id)
        controller.onNewFolderConfirmed()
        assertNull(controller.request)
    }

    @Test
    fun `granted move moves the videos, reports it and clears the selection`() = runTest {
        val [controller, fake] = newController()
        controller.onVideoHeld(sample[0].id)
        controller.onVideoClicked(sample[3])
        controller.onMoveDestinationChosen(controller.moveDestinations.first { it.name == "Movies" })
        controller.onRequestResult(true)
        runCurrent()
        assertEquals(listOf(listOf(1L, 4L) to "Movies/"), fake.moves)
        assertEquals(LibraryNote.Moved(2, 2, "Movies"), controller.message)
        assertNull(controller.request)
        assertFalse(controller.selecting)
        assertEquals(2, fake.loads)
    }

    @Test
    fun `a move that only partly worked says how many`() = runTest {
        val [controller, fake] = newController()
        fake.movedCount = 1
        controller.onVideoHeld(sample[0].id)
        controller.onVideoClicked(sample[3])
        controller.onMoveDestinationChosen(controller.moveDestinations.first { it.name == "Movies" })
        controller.onRequestResult(true)
        runCurrent()
        assertEquals(LibraryNote.Moved(1, 2, "Movies"), controller.message)
    }

    @Test
    fun `a move that failed says so`() = runTest {
        val [controller, fake] = newController()
        fake.movedCount = 0
        controller.onVideoHeld(sample[0].id)
        controller.onMoveDestinationChosen(controller.moveDestinations.first { it.name == "Movies" })
        controller.onRequestResult(true)
        runCurrent()
        assertEquals(LibraryNote.MoveFailed, controller.message)
    }

    @Test
    fun `a refused dialog changes nothing and keeps the selection`() = runTest {
        val [controller, fake] = newController()
        controller.onVideoHeld(sample[0].id)
        controller.onMoveDestinationChosen(controller.moveDestinations.first { it.name == "Movies" })
        controller.onRequestResult(false)
        runCurrent()
        assertNull(controller.request)
        assertNull(controller.message)
        assertTrue(fake.moves.isEmpty())
        assertEquals(setOf(1L), controller.selectedIds)
    }

    @Test
    fun `the share button offers the picked videos to other apps`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(2)
        controller.onVideoHeld(3)
        controller.onShareClicked()
        assertEquals(listOf(sample[1], sample[2]), controller.shareRequest)
    }

    @Test
    fun `once the share sheet is open picking ends`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(2)
        controller.onShareClicked()
        controller.onShareLaunched()
        assertNull(controller.shareRequest)
        assertFalse(controller.selecting)
    }

    @Test
    fun `the share button does nothing when nothing is picked`() = runTest {
        val [controller, _] = newController()
        controller.onShareClicked()
        assertNull(controller.shareRequest)
    }

    @Test
    fun `the delete button asks Android to trash the picked videos`() = runTest {
        val [controller, fake] = newController()
        controller.onVideoHeld(sample[1].id)
        controller.onVideoClicked(sample[2])
        controller.onDeleteClicked()
        assertEquals(LibraryRequest.Trash(listOf(sample[1], sample[2])), controller.request)
        controller.requestSender()
        assertEquals(listOf(listOf(2L, 3L)), fake.trashRequests)
    }

    @Test
    fun `the delete button does nothing when nothing is picked`() = runTest {
        val [controller, _] = newController()
        controller.onDeleteClicked()
        assertNull(controller.request)
    }

    @Test
    fun `a granted trash reports it, clears the selection and tells who was trashed`() = runTest {
        val [controller, fake] = newController()
        var trashed: Set<Long> = emptySet()
        controller.onVideosTrashed = { trashed = it }
        controller.onVideoHeld(sample[1].id)
        controller.onDeleteClicked()
        fake.videos = sample.filter { it.id != 2L }
        controller.onRequestResult(true)
        runCurrent()
        assertEquals(LibraryNote.Trashed(1), controller.message)
        assertEquals(setOf(2L), trashed)
        assertFalse(controller.selecting)
        assertEquals(4, controller.allVideos.size)
    }

    @Test
    fun `a refused trash keeps the videos and the selection`() = runTest {
        val [controller, _] = newController()
        var trashed = false
        controller.onVideosTrashed = { trashed = true }
        controller.onVideoHeld(sample[1].id)
        controller.onDeleteClicked()
        controller.onRequestResult(false)
        assertFalse(trashed)
        assertTrue(controller.selecting)
        assertNull(controller.message)
    }

    @Test
    fun `a second request waits while one is open`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[1].id)
        controller.onDeleteClicked()
        controller.onMoveClicked()
        assertFalse(controller.moveDialogVisible)
    }

    @Test
    fun `trashing the last video of the open folder returns to the folders`() = runTest {
        val [controller, fake] = newController()
        controller.onFolderOpened("Camera")
        controller.onVideoHeld(sample[0].id)
        controller.onDeleteClicked()
        fake.videos = sample.filter { it.id != 1L }
        controller.onRequestResult(true)
        runCurrent()
        assertNull(controller.folder)
    }

    @Test
    fun `the message goes away once shown`() = runTest {
        val [controller, _] = newController()
        controller.onVideoHeld(sample[1].id)
        controller.onDeleteClicked()
        controller.onRequestResult(true)
        runCurrent()
        controller.onMessageShown()
        assertNull(controller.message)
    }
}
