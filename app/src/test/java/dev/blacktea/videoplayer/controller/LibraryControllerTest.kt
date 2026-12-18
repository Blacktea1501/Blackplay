package dev.blacktea.videoplayer.controller

import dev.blacktea.videoplayer.model.VideoItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryControllerTest {
    private fun video(
        id: Long,
        title: String,
        folder: String = "Movies",
        durationMs: Long = 60_000,
        sizeBytes: Long = 1_000,
        addedSeconds: Long = id,
    ) = VideoItem(id, title, durationMs, sizeBytes, addedSeconds, 1920, 1080, folder)

    private val sample = listOf(
        video(1, "Holiday in Spain", folder = "Camera", durationMs = 30_000, sizeBytes = 5_000, addedSeconds = 100),
        video(2, "big buck bunny", folder = "Movies", durationMs = 600_000, sizeBytes = 9_000, addedSeconds = 300),
        video(3, "Alpha test", folder = "Movies", durationMs = 90_000, sizeBytes = 1_000, addedSeconds = 200),
        video(4, "Zoo trip", folder = "Camera", durationMs = 10_000, sizeBytes = 3_000, addedSeconds = 50),
    )

    private fun TestScope.newController(videos: List<VideoItem> = sample, granted: Boolean = true): Pair<LibraryController, FakeVideoLibrary> {
        val fake = FakeVideoLibrary(videos)
        val controller = LibraryController(fake, backgroundScope)
        controller.onAccessChecked(granted)
        runCurrent()
        return controller to fake
    }

    @Test
    fun `videos load once access is granted`() = runTest {
        val [controller, fake] = newController()
        assertTrue(controller.loaded)
        assertFalse(controller.loading)
        assertEquals(4, controller.allVideos.size)
        assertEquals(1, fake.loads)
    }

    @Test
    fun `without access nothing loads and the list is empty`() = runTest {
        val [controller, fake] = newController(granted = false)
        assertFalse(controller.hasAccess)
        assertTrue(controller.loaded)
        assertTrue(controller.videos.isEmpty())
        assertEquals(0, fake.loads)
    }

    @Test
    fun `granting access later loads the videos`() = runTest {
        val [controller, fake] = newController(granted = false)
        controller.onAccessChecked(true)
        runCurrent()
        assertEquals(4, controller.videos.size)
        assertEquals(1, fake.loads)
    }

    @Test
    fun `taking access away empties the list`() = runTest {
        val [controller, _] = newController()
        controller.onAccessChecked(false)
        assertTrue(controller.videos.isEmpty())
    }

    @Test
    fun `the newest video comes first by default`() = runTest {
        val [controller, _] = newController()
        assertEquals(listOf(2L, 3L, 1L, 4L), controller.videos.map { it.id })
    }

    @Test
    fun `sort orders`() = runTest {
        val [controller, _] = newController()
        controller.onSortSelected(LibrarySort.OLDEST)
        assertEquals(listOf(4L, 1L, 3L, 2L), controller.videos.map { it.id })
        controller.onSortSelected(LibrarySort.NAME)
        assertEquals(listOf(3L, 2L, 1L, 4L), controller.videos.map { it.id })
        controller.onSortSelected(LibrarySort.LONGEST)
        assertEquals(listOf(2L, 3L, 1L, 4L), controller.videos.map { it.id })
        controller.onSortSelected(LibrarySort.LARGEST)
        assertEquals(listOf(2L, 1L, 4L, 3L), controller.videos.map { it.id })
    }

    @Test
    fun `choosing a sort order closes the menu`() = runTest {
        val [controller, _] = newController()
        controller.onSortButtonClicked()
        assertTrue(controller.sortMenuVisible)
        controller.onSortSelected(LibrarySort.NAME)
        assertFalse(controller.sortMenuVisible)
    }

    @Test
    fun `search ignores case and matches part of a word`() = runTest {
        val [controller, _] = newController()
        controller.onQueryChanged("BUCK")
        assertEquals(listOf(2L), controller.videos.map { it.id })
    }

    @Test
    fun `every search word must match`() = runTest {
        val [controller, _] = newController()
        controller.onQueryChanged("holiday spain")
        assertEquals(listOf(1L), controller.videos.map { it.id })
        controller.onQueryChanged("holiday bunny")
        assertTrue(controller.videos.isEmpty())
    }

    @Test
    fun `search also matches the folder name`() = runTest {
        val [controller, _] = newController()
        controller.onQueryChanged("camera")
        assertEquals(setOf(1L, 4L), controller.videos.map { it.id }.toSet())
    }

    @Test
    fun `a blank search shows everything`() = runTest {
        val [controller, _] = newController()
        controller.onQueryChanged("   ")
        assertEquals(4, controller.videos.size)
    }

    @Test
    fun `folders are listed fullest first`() = runTest {
        val [controller, _] = newController(sample + video(5, "Extra", folder = "Movies"))
        assertEquals(listOf("Movies", "Camera"), controller.folders)
    }

    @Test
    fun `choosing a folder filters, and null shows all again`() = runTest {
        val [controller, _] = newController()
        controller.onFolderSelected("Camera")
        assertEquals(setOf(1L, 4L), controller.videos.map { it.id }.toSet())
        controller.onFolderSelected(null)
        assertEquals(4, controller.videos.size)
    }

    @Test
    fun `search and folder work together`() = runTest {
        val [controller, _] = newController()
        controller.onFolderSelected("Movies")
        controller.onQueryChanged("alpha")
        assertEquals(listOf(3L), controller.videos.map { it.id })
    }

    @Test
    fun `a folder that disappears is cleared on refresh`() = runTest {
        val [controller, fake] = newController()
        controller.onFolderSelected("Camera")
        fake.videos = sample.filter { it.folder == "Movies" }
        controller.refresh()
        runCurrent()
        assertNull(controller.folder)
        assertEquals(2, controller.videos.size)
    }

    @Test
    fun `refresh keeps the list on screen while reading again`() = runTest {
        val [controller, _] = newController()
        controller.refresh()
        assertFalse(controller.loading)
        assertEquals(4, controller.allVideos.size)
    }

    @Test
    fun `scrolling down makes the header compact`() = runTest {
        val [controller, _] = newController()
        assertFalse(controller.compactHeader)
        controller.onListScrolled(-50f)
        assertFalse(controller.compactHeader)
        controller.onListScrolled(-100f)
        assertTrue(controller.compactHeader)
    }

    @Test
    fun `scrolling back up makes the header big again`() = runTest {
        val [controller, _] = newController()
        controller.onListScrolled(-300f)
        controller.onListScrolled(40f)
        assertTrue(controller.compactHeader)
        controller.onListScrolled(40f)
        assertFalse(controller.compactHeader)
    }

    @Test
    fun `a wobble does not change the header`() = runTest {
        val [controller, _] = newController()
        repeat(20) {
            controller.onListScrolled(-30f)
            controller.onListScrolled(20f)
        }
        assertFalse(controller.compactHeader)
    }

    @Test
    fun `reaching the top always shows the big header`() = runTest {
        val [controller, _] = newController()
        controller.onListScrolled(-300f)
        controller.onListAtTop()
        assertFalse(controller.compactHeader)
    }
}
