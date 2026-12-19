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
        assertFalse(controller.selection.selecting)
        assertTrue(controller.selection.selectedVideos.isEmpty())
    }

    @Test
    fun `holding a video starts picking with it`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[1].id)
        assertTrue(controller.selection.selecting)
        assertEquals(setOf(2L), controller.selection.selectedIds)
    }

    @Test
    fun `dragging over videos picks each of them`() = runTest {
        val [controller, _] = newController()
        controller.onFolderOpened("Movies")
        controller.selection.onVideoHeld(2)
        controller.selection.onVideoHeld(3)
        assertEquals(setOf(2L, 3L), controller.selection.selectedIds)
    }

    @Test
    fun `dragging back over a picked video keeps it picked`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(2)
        controller.selection.onVideoHeld(3)
        controller.selection.onVideoHeld(2)
        assertEquals(setOf(2L, 3L), controller.selection.selectedIds)
    }

    @Test
    fun `holding something that is not a listed video picks nothing`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(99)
        assertFalse(controller.selection.selecting)
    }

    @Test
    fun `picking is offered only where Android allows changes`() = runTest {
        assertTrue(newController().first.selection.canSelect)
        assertFalse(newController(canManage = false).first.selection.canSelect)
    }

    @Test
    fun `a tap while picking adds and removes videos instead of playing`() = runTest {
        val [controller, _] = newController()
        val played = mutableListOf<VideoItem>()
        controller.onVideoChosen = { played += it }
        controller.selection.onVideoHeld(sample[1].id)
        controller.onVideoClicked(sample[2])
        assertEquals(setOf(2L, 3L), controller.selection.selectedIds)
        controller.onVideoClicked(sample[2])
        assertEquals(setOf(2L), controller.selection.selectedIds)
        assertTrue(played.isEmpty())
    }

    @Test
    fun `a tap while not picking plays the video`() = runTest {
        val [controller, _] = newController()
        val played = mutableListOf<VideoItem>()
        controller.onVideoChosen = { played += it }
        controller.onVideoClicked(sample[0])
        assertEquals(listOf(sample[0]), played)
        assertFalse(controller.selection.selecting)
    }

    @Test
    fun `unticking the last video ends picking`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[1].id)
        controller.onVideoClicked(sample[1])
        assertFalse(controller.selection.selecting)
    }

    @Test
    fun `holding a video does nothing where Android does not allow changes`() = runTest {
        val [controller, _] = newController(canManage = false)
        controller.selection.onVideoHeld(sample[1].id)
        assertFalse(controller.selection.selecting)
    }

    @Test
    fun `select all picks the listed videos, and a second tap picks none`() = runTest {
        val [controller, _] = newController()
        controller.onFolderOpened("Movies")
        controller.selection.onVideoHeld(sample[1].id)
        assertFalse(controller.selection.allSelected)
        controller.selection.onSelectAllClicked()
        assertEquals(setOf(2L, 3L), controller.selection.selectedIds)
        assertTrue(controller.selection.allSelected)
        controller.selection.onSelectAllClicked()
        assertFalse(controller.selection.selecting)
    }

    @Test
    fun `clearing the selection stops picking`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[1].id)
        controller.selection.onCancelled()
        assertFalse(controller.selection.selecting)
    }

    @Test
    fun `opening or closing a folder clears the selection`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[1].id)
        controller.onFolderOpened("Camera")
        assertFalse(controller.selection.selecting)
        controller.selection.onVideoHeld(sample[0].id)
        controller.onFolderClosed()
        assertFalse(controller.selection.selecting)
    }

    @Test
    fun `reading the list again drops picked videos that are gone`() = runTest {
        val [controller, fake] = newController()
        controller.selection.onVideoHeld(sample[1].id)
        controller.onVideoClicked(sample[2])
        fake.videos = sample.filter { it.id != 2L }
        controller.refresh()
        runCurrent()
        assertEquals(setOf(3L), controller.selection.selectedIds)
    }

    @Test
    fun `move destinations are every folder the picked videos are not all in`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[0].id)
        assertEquals(setOf("Movies", "Trips", "Holiday"), controller.selection.moveDestinations.map { it.name }.toSet())
    }

    @Test
    fun `a folder Android refuses for videos moves them to the same name under Movies`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[1].id)
        // Holiday is under Download, which Android refuses for videos.
        val holiday = controller.selection.moveDestinations.first { it.name == "Holiday" }
        assertEquals(DestinationDetails(1, "Movies/Holiday"), controller.selection.destinationDetails(holiday))
        controller.selection.onMoveDestinationChosen(holiday)
        assertEquals(LibraryRequest.Move(listOf(sample[1]), "Movies/Holiday/", "Holiday"), controller.selection.request)
    }

    @Test
    fun `an allowed folder shows only its video count`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[0].id)
        assertEquals(DestinationDetails(2, null), controller.selection.destinationDetails(controller.selection.moveDestinations.first { it.name == "Movies" }))
    }

    @Test
    fun `a folder is no destination when every picked video is in it already`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[1].id)
        controller.onVideoClicked(sample[2])
        assertFalse("Movies" in controller.selection.moveDestinations.map { it.name })
        controller.onVideoClicked(sample[0])
        assertTrue("Movies" in controller.selection.moveDestinations.map { it.name })
    }

    @Test
    fun `the new folder name loses characters Android does not allow`() = runTest {
        val [controller, _] = newController()
        controller.selection.newFolderState.setTextAndPlaceCursorAtEnd("  Trip: 2026 /  \"best\"?  ")
        assertEquals("Trip 2026 best", controller.selection.newFolderName)
        assertTrue(controller.selection.canCreateFolder)
    }

    @Test
    fun `a name of only illegal characters or dots cannot make a folder`() = runTest {
        val [controller, _] = newController()
        controller.selection.newFolderState.setTextAndPlaceCursorAtEnd("*?:")
        assertFalse(controller.selection.canCreateFolder)
        controller.selection.newFolderState.setTextAndPlaceCursorAtEnd("...")
        assertFalse(controller.selection.canCreateFolder)
        controller.selection.newFolderState.setTextAndPlaceCursorAtEnd("   ")
        assertFalse(controller.selection.canCreateFolder)
    }

    @Test
    fun `a long folder name is cut`() = runTest {
        val [controller, _] = newController()
        controller.selection.newFolderState.setTextAndPlaceCursorAtEnd("a".repeat(200))
        assertEquals(60, controller.selection.newFolderName.length)
    }

    @Test
    fun `the move button opens the dialog with an empty name`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[0].id)
        controller.selection.newFolderState.setTextAndPlaceCursorAtEnd("old")
        controller.selection.onMoveClicked()
        assertTrue(controller.selection.moveDialogVisible)
        assertEquals("", controller.selection.newFolderName)
        controller.selection.onMoveDialogDismissed()
        assertFalse(controller.selection.moveDialogVisible)
    }

    @Test
    fun `the move button does nothing when nothing is picked`() = runTest {
        val [controller, _] = newController()
        controller.selection.onMoveClicked()
        assertFalse(controller.selection.moveDialogVisible)
    }

    @Test
    fun `choosing a folder asks Android for write access`() = runTest {
        val [controller, fake] = newController()
        controller.selection.onVideoHeld(sample[0].id)
        controller.selection.onMoveClicked()
        val target = controller.selection.moveDestinations.first { it.name == "Movies" }
        controller.selection.onMoveDestinationChosen(target)
        assertFalse(controller.selection.moveDialogVisible)
        assertEquals(LibraryRequest.Move(listOf(sample[0]), "Movies/", "Movies"), controller.selection.request)
        controller.selection.requestSender()
        assertEquals(listOf(listOf(1L)), fake.writeRequests)
    }

    @Test
    fun `a new folder is made under Movies`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[0].id)
        controller.selection.newFolderState.setTextAndPlaceCursorAtEnd("Trip 2026")
        controller.selection.onNewFolderConfirmed()
        assertEquals(LibraryRequest.Move(listOf(sample[0]), "Movies/Trip 2026/", "Trip 2026"), controller.selection.request)
    }

    @Test
    fun `a typed name that matches a folder uses that folder`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[0].id)
        controller.selection.newFolderState.setTextAndPlaceCursorAtEnd("trips")
        controller.selection.onNewFolderConfirmed()
        assertEquals(LibraryRequest.Move(listOf(sample[0]), "Movies/Trips/", "Trips"), controller.selection.request)
    }

    @Test
    fun `an empty name makes no folder`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[0].id)
        controller.selection.onNewFolderConfirmed()
        assertNull(controller.selection.request)
    }

    @Test
    fun `granted move moves the videos, reports it and clears the selection`() = runTest {
        val [controller, fake] = newController()
        controller.selection.onVideoHeld(sample[0].id)
        controller.onVideoClicked(sample[3])
        controller.selection.onMoveDestinationChosen(controller.selection.moveDestinations.first { it.name == "Movies" })
        controller.selection.onRequestResult(true)
        runCurrent()
        assertEquals(listOf(listOf(1L, 4L) to "Movies/"), fake.moves)
        assertEquals(LibraryNote.Moved(2, 2, "Movies"), controller.selection.message)
        assertNull(controller.selection.request)
        assertFalse(controller.selection.selecting)
        assertEquals(2, fake.loads)
    }

    @Test
    fun `a move that only partly worked says how many`() = runTest {
        val [controller, fake] = newController()
        fake.movedCount = 1
        controller.selection.onVideoHeld(sample[0].id)
        controller.onVideoClicked(sample[3])
        controller.selection.onMoveDestinationChosen(controller.selection.moveDestinations.first { it.name == "Movies" })
        controller.selection.onRequestResult(true)
        runCurrent()
        assertEquals(LibraryNote.Moved(1, 2, "Movies"), controller.selection.message)
    }

    @Test
    fun `a move that failed says so`() = runTest {
        val [controller, fake] = newController()
        fake.movedCount = 0
        controller.selection.onVideoHeld(sample[0].id)
        controller.selection.onMoveDestinationChosen(controller.selection.moveDestinations.first { it.name == "Movies" })
        controller.selection.onRequestResult(true)
        runCurrent()
        assertEquals(LibraryNote.MoveFailed, controller.selection.message)
    }

    @Test
    fun `a refused dialog changes nothing and keeps the selection`() = runTest {
        val [controller, fake] = newController()
        controller.selection.onVideoHeld(sample[0].id)
        controller.selection.onMoveDestinationChosen(controller.selection.moveDestinations.first { it.name == "Movies" })
        controller.selection.onRequestResult(false)
        runCurrent()
        assertNull(controller.selection.request)
        assertNull(controller.selection.message)
        assertTrue(fake.moves.isEmpty())
        assertEquals(setOf(1L), controller.selection.selectedIds)
    }

    @Test
    fun `the share button offers the picked videos to other apps`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(2)
        controller.selection.onVideoHeld(3)
        controller.selection.onShareClicked()
        assertEquals(listOf(sample[1], sample[2]), controller.selection.shareRequest)
    }

    @Test
    fun `once the share sheet is open picking ends`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(2)
        controller.selection.onShareClicked()
        controller.selection.onShareLaunched()
        assertNull(controller.selection.shareRequest)
        assertFalse(controller.selection.selecting)
    }

    @Test
    fun `the share button does nothing when nothing is picked`() = runTest {
        val [controller, _] = newController()
        controller.selection.onShareClicked()
        assertNull(controller.selection.shareRequest)
    }

    @Test
    fun `the delete button asks Android to trash the picked videos`() = runTest {
        val [controller, fake] = newController()
        controller.selection.onVideoHeld(sample[1].id)
        controller.onVideoClicked(sample[2])
        controller.selection.onDeleteClicked()
        assertEquals(LibraryRequest.Trash(listOf(sample[1], sample[2])), controller.selection.request)
        controller.selection.requestSender()
        assertEquals(listOf(listOf(2L, 3L)), fake.trashRequests)
    }

    @Test
    fun `the delete button does nothing when nothing is picked`() = runTest {
        val [controller, _] = newController()
        controller.selection.onDeleteClicked()
        assertNull(controller.selection.request)
    }

    @Test
    fun `a granted trash reports it, clears the selection and tells who was trashed`() = runTest {
        val [controller, fake] = newController()
        var trashed: Set<Long> = emptySet()
        controller.onVideosTrashed = { trashed = it }
        controller.selection.onVideoHeld(sample[1].id)
        controller.selection.onDeleteClicked()
        fake.videos = sample.filter { it.id != 2L }
        controller.selection.onRequestResult(true)
        runCurrent()
        assertEquals(LibraryNote.Trashed(1), controller.selection.message)
        assertEquals(setOf(2L), trashed)
        assertFalse(controller.selection.selecting)
        assertEquals(4, controller.allVideos.size)
    }

    @Test
    fun `a refused trash keeps the videos and the selection`() = runTest {
        val [controller, _] = newController()
        var trashed = false
        controller.onVideosTrashed = { trashed = true }
        controller.selection.onVideoHeld(sample[1].id)
        controller.selection.onDeleteClicked()
        controller.selection.onRequestResult(false)
        assertFalse(trashed)
        assertTrue(controller.selection.selecting)
        assertNull(controller.selection.message)
    }

    @Test
    fun `a second request waits while one is open`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[1].id)
        controller.selection.onDeleteClicked()
        controller.selection.onMoveClicked()
        assertFalse(controller.selection.moveDialogVisible)
    }

    @Test
    fun `trashing the last video of the open folder returns to the folders`() = runTest {
        val [controller, fake] = newController()
        controller.onFolderOpened("Camera")
        controller.selection.onVideoHeld(sample[0].id)
        controller.selection.onDeleteClicked()
        fake.videos = sample.filter { it.id != 1L }
        controller.selection.onRequestResult(true)
        runCurrent()
        assertNull(controller.folder)
    }

    @Test
    fun `the message goes away once shown`() = runTest {
        val [controller, _] = newController()
        controller.selection.onVideoHeld(sample[1].id)
        controller.selection.onDeleteClicked()
        controller.selection.onRequestResult(true)
        runCurrent()
        controller.selection.onMessageShown()
        assertNull(controller.selection.message)
    }
}
