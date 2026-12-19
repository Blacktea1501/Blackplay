package dev.blacktea.videoplayer.controller

import dev.blacktea.videoplayer.model.MemoryFavoriteStore
import dev.blacktea.videoplayer.model.MemoryPinnedFolderStore
import dev.blacktea.videoplayer.model.MemorySortStore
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
        assertEquals(4, controller.allVideos.size)
        assertEquals(1, fake.loads)
    }

    @Test
    fun `without access nothing loads and the list is empty`() = runTest {
        val [controller, fake] = newController(granted = false)
        assertFalse(controller.hasAccess)
        assertFalse(controller.loaded)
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
    fun `access given back counts as not read until the list is read again`() = runTest {
        val [controller, _] = newController()
        controller.onAccessChecked(false)
        controller.onAccessChecked(true)
        // Still reading: the view shows the spinner, not "No videos".
        assertFalse(controller.loaded)
        runCurrent()
        assertTrue(controller.loaded)
        assertEquals(4, controller.allVideos.size)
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
    fun `the chosen sort orders are kept and found again`() = runTest {
        val store = MemorySortStore()
        val first = LibraryController(FakeVideoLibrary(sample), backgroundScope, sortStore = store)
        first.onSortSelected(LibrarySort.LARGEST)
        first.onFolderSortSelected(FolderSort.MOST_VIDEOS)
        val second = LibraryController(FakeVideoLibrary(sample), backgroundScope, sortStore = store)
        assertEquals(LibrarySort.LARGEST, second.sort)
        assertEquals(FolderSort.MOST_VIDEOS, second.folderSort)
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
    fun `the top level lists the folders, the one with the newest video first`() = runTest {
        val [controller, _] = newController()
        assertTrue(controller.showingFolders)
        // Movies holds video 2 (added 300), Camera's newest is video 1 (added 100).
        assertEquals(listOf("Movies", "Camera"), controller.folderItems.map { it.name })
        assertEquals(listOf(2, 2), controller.folderItems.map { it.videoCount })
    }

    @Test
    fun `a folder is represented by its newest video`() = runTest {
        val [controller, _] = newController()
        val covers = controller.folderItems.associate { it.name to it.cover.id }
        assertEquals(2L, covers["Movies"])
        assertEquals(1L, covers["Camera"])
    }

    @Test
    fun `folder labels come from the function the app passes in`() = runTest {
        val labels = { name: String -> if (name.isEmpty()) "Andere" else defaultFolderLabel(name) }
        val controller = LibraryController(FakeVideoLibrary(sample + video(5, "Loose", folder = "")), backgroundScope, labelOf = labels)
        controller.onAccessChecked(true)
        runCurrent()
        assertEquals("Andere", controller.folderItems.single { it.name.isEmpty() }.label)
        controller.onFolderOpened("")
        assertEquals("Andere", controller.folderLabel)
    }

    @Test
    fun `videos without a folder name are listed as Other`() = runTest {
        val [controller, _] = newController(sample + video(5, "Loose", folder = ""))
        val other = controller.folderItems.single { it.name.isEmpty() }
        assertEquals("Other", other.label)
        controller.onFolderOpened("")
        assertEquals("Other", controller.folderLabel)
        assertEquals(listOf(5L), controller.videos.map { it.id })
    }

    @Test
    fun `opening a folder shows only its videos`() = runTest {
        val [controller, _] = newController()
        controller.onFolderOpened("Camera")
        assertFalse(controller.showingFolders)
        assertEquals("Camera", controller.folderLabel)
        assertEquals(setOf(1L, 4L), controller.videos.map { it.id }.toSet())
    }

    @Test
    fun `closing the folder goes back to the folders and clears the search`() = runTest {
        val [controller, _] = newController()
        controller.onFolderOpened("Movies")
        controller.onQueryChanged("alpha")
        controller.onFolderClosed()
        assertNull(controller.folder)
        assertEquals("", controller.query)
        assertTrue(controller.showingFolders)
    }

    @Test
    fun `the folder list keeps its scroll position while a folder is open`() = runTest {
        val [controller, _] = newController()
        val folders = controller.scrollKey
        controller.onScrollPositionChanged(folders, 3, 40)
        controller.onFolderOpened("Camera")
        controller.onFolderClosed()
        assertEquals(ScrollPosition(3, 40), controller.scrollPositionOf(controller.scrollKey))
    }

    @Test
    fun `a video list keeps its scroll position until its folder is opened again`() = runTest {
        val [controller, _] = newController()
        controller.onFolderOpened("Camera")
        controller.onScrollPositionChanged(controller.scrollKey, 5, 12)
        assertEquals(ScrollPosition(5, 12), controller.scrollPositionOf(controller.scrollKey))
        controller.onFolderClosed()
        controller.onFolderOpened("Camera")
        assertEquals(ScrollPosition(), controller.scrollPositionOf(controller.scrollKey))
    }

    @Test
    fun `search results do not keep a scroll position`() = runTest {
        val [controller, _] = newController()
        controller.onQueryChanged("alpha")
        assertNull(controller.scrollKey)
        controller.onScrollPositionChanged(controller.scrollKey, 4, 0)
        assertEquals(ScrollPosition(), controller.scrollPositionOf(controller.scrollKey))
    }

    @Test
    fun `a search at the top level looks for folders, not videos`() = runTest {
        val [controller, _] = newController()
        controller.onQueryChanged("CAM")
        assertTrue(controller.showingFolders)
        assertEquals(listOf("Camera"), controller.matchingFolders.map { it.name })
        // No folder is called after a video title.
        controller.onQueryChanged("alpha")
        assertTrue(controller.matchingFolders.isEmpty())
        assertFalse(controller.hasResults)
    }

    @Test
    fun `folder sort orders`() = runTest {
        val [controller, _] = newController(sample + video(5, "Extra", folder = "Camera", addedSeconds = 10) + video(6, "Solo", folder = "Aaa", addedSeconds = 400))
        // Newest video: Aaa 400, Movies 300, Camera 100.
        assertEquals(listOf("Aaa", "Movies", "Camera"), controller.matchingFolders.map { it.name })
        controller.onFolderSortSelected(FolderSort.NAME)
        assertEquals(listOf("Aaa", "Camera", "Movies"), controller.matchingFolders.map { it.name })
        controller.onFolderSortSelected(FolderSort.MOST_VIDEOS)
        // Camera holds 3 videos, Movies 2, Aaa 1.
        assertEquals(listOf("Camera", "Movies", "Aaa"), controller.matchingFolders.map { it.name })
    }

    @Test
    fun `choosing a folder sort order closes the menu and leaves the video sort alone`() = runTest {
        val [controller, _] = newController()
        controller.onSortButtonClicked()
        controller.onFolderSortSelected(FolderSort.NAME)
        assertFalse(controller.sortMenuVisible)
        assertEquals(LibrarySort.NEWEST, controller.sort)
    }

    @Test
    fun `holding a folder opens its menu and pinning closes it`() = runTest {
        val [controller, _] = newController()
        controller.onFolderHeld("Camera")
        assertEquals("Camera", controller.folderMenu)
        controller.onPinToggled("Camera")
        assertNull(controller.folderMenu)
        assertTrue(controller.isPinned("Camera"))
    }

    @Test
    fun `a pinned folder stays at the top whatever the sort order`() = runTest {
        val [controller, _] = newController()
        // Movies is first by default, since it holds the newest video.
        controller.onPinToggled("Camera")
        assertEquals(listOf("Camera", "Movies"), controller.matchingFolders.map { it.name })
        controller.onFolderSortSelected(FolderSort.NAME)
        assertEquals(listOf("Camera", "Movies"), controller.matchingFolders.map { it.name })
        controller.onFolderSortSelected(FolderSort.MOST_VIDEOS)
        assertEquals("Camera", controller.matchingFolders.first().name)
    }

    @Test
    fun `unpinning puts the folder back in order`() = runTest {
        val [controller, _] = newController()
        controller.onPinToggled("Camera")
        controller.onPinToggled("Camera")
        assertFalse(controller.isPinned("Camera"))
        assertEquals(listOf("Movies", "Camera"), controller.matchingFolders.map { it.name })
    }

    @Test
    fun `pinned folders are kept and found again`() = runTest {
        val store = MemoryPinnedFolderStore()
        val first = LibraryController(FakeVideoLibrary(sample), backgroundScope, store)
        first.onPinToggled("Camera")
        val second = LibraryController(FakeVideoLibrary(sample), backgroundScope, store)
        assertTrue(second.isPinned("Camera"))
    }

    @Test
    fun `pinned folders also stay first in a search`() = runTest {
        val [controller, _] = newController()
        controller.onPinToggled("Camera")
        controller.onQueryChanged("a")
        assertEquals("Camera", controller.matchingFolders.first().name)
    }

    @Test
    fun `no Favorites folder shows until a video is a favorite`() = runTest {
        val [controller, _] = newController()
        assertFalse(controller.matchingFolders.any { it.name == FAVORITES_FOLDER })
        controller.onFavoriteToggled(4)
        val favorites = controller.matchingFolders.first()
        assertEquals(FAVORITES_FOLDER, favorites.name)
        assertEquals("Favorites", favorites.label)
        assertEquals(1, favorites.videoCount)
    }

    @Test
    fun `the Favorites folder lists the favorites from every folder`() = runTest {
        val [controller, _] = newController()
        controller.onFavoriteToggled(1)
        controller.onFavoriteToggled(3)
        controller.onFolderOpened(FAVORITES_FOLDER)
        assertEquals("Favorites", controller.folderLabel)
        assertEquals(setOf(1L, 3L), controller.videos.map { it.id }.toSet())
    }

    @Test
    fun `the Favorites folder comes before pinned folders and is not a move destination`() = runTest {
        val [controller, _] = newController()
        controller.onPinToggled("Camera")
        controller.onFavoriteToggled(2)
        assertEquals(listOf(FAVORITES_FOLDER, "Camera", "Movies"), controller.matchingFolders.map { it.name })
        assertFalse(controller.folderItems.any { it.name == FAVORITES_FOLDER })
    }

    @Test
    fun `the Favorites folder cannot be pinned`() = runTest {
        val [controller, _] = newController()
        controller.onFavoriteToggled(2)
        controller.onFolderHeld(FAVORITES_FOLDER)
        assertNull(controller.folderMenu)
    }

    @Test
    fun `removing the last favorite while in the Favorites folder goes back to the folders`() = runTest {
        val [controller, _] = newController()
        controller.onFavoriteToggled(2)
        controller.onFolderOpened(FAVORITES_FOLDER)
        controller.onFavoriteToggled(2)
        assertNull(controller.folder)
        assertFalse(controller.isFavorite(2))
    }

    @Test
    fun `favorites are kept and found again`() = runTest {
        val store = MemoryFavoriteStore()
        val first = LibraryController(FakeVideoLibrary(sample), backgroundScope, favoriteStore = store)
        first.onFavoriteToggled(3)
        val second = LibraryController(FakeVideoLibrary(sample), backgroundScope, favoriteStore = store)
        assertTrue(second.isFavorite(3))
    }

    @Test
    fun `a favorite whose video is gone is forgotten on refresh`() = runTest {
        val [controller, fake] = newController()
        controller.onFavoriteToggled(2)
        controller.onFavoriteToggled(3)
        fake.videos = sample.filter { it.id != 2L }
        controller.refresh()
        runCurrent()
        assertEquals(setOf(3L), controller.favoriteIds)
    }

    @Test
    fun `next and previous stay among the favorites when played from the Favorites folder`() = runTest {
        val [controller, _] = newController()
        controller.onFavoriteToggled(1)
        controller.onFavoriteToggled(3)
        controller.onFolderOpened(FAVORITES_FOLDER)
        assertEquals(setOf(1L, 3L), controller.playlistAround(1).map { it.id }.toSet())
    }

    @Test
    fun `a blank search at the top level lists every folder`() = runTest {
        val [controller, _] = newController()
        controller.onQueryChanged("  ")
        assertFalse(controller.searching)
        assertEquals(listOf("Movies", "Camera"), controller.matchingFolders.map { it.name })
    }

    @Test
    fun `searching folders does not change the folders that videos can be moved to`() = runTest {
        val [controller, _] = newController()
        controller.onQueryChanged("cam")
        assertEquals(2, controller.folderItems.size)
    }

    @Test
    fun `opening a found folder clears the search and lists all its videos`() = runTest {
        val [controller, _] = newController()
        controller.onQueryChanged("cam")
        controller.onFolderOpened("Camera")
        assertEquals("", controller.query)
        assertEquals(setOf(1L, 4L), controller.videos.map { it.id }.toSet())
    }

    @Test
    fun `inside a folder the search looks at video titles only`() = runTest {
        val [controller, _] = newController()
        controller.onFolderOpened("Camera")
        controller.onQueryChanged("camera")
        assertTrue(controller.videos.isEmpty())
        assertFalse(controller.hasResults)
        controller.onQueryChanged("zoo")
        assertEquals(listOf(4L), controller.videos.map { it.id })
    }

    @Test
    fun `the search looks for folders until one is opened`() = runTest {
        val [controller, _] = newController()
        assertTrue(controller.showingFolders)
        controller.onFolderOpened("Camera")
        assertFalse(controller.showingFolders)
    }

    @Test
    fun `search and folder work together`() = runTest {
        val [controller, _] = newController()
        controller.onFolderOpened("Movies")
        controller.onQueryChanged("alpha")
        assertEquals(listOf(3L), controller.videos.map { it.id })
    }

    @Test
    fun `a folder that disappears is closed on refresh`() = runTest {
        val [controller, fake] = newController()
        controller.onFolderOpened("Camera")
        fake.videos = sample.filter { it.folder == "Movies" }
        controller.refresh()
        runCurrent()
        assertNull(controller.folder)
        assertEquals(1, controller.folderItems.size)
    }

    @Test
    fun `next and previous move through the folder of the open video, in the chosen order`() = runTest {
        val [controller, _] = newController()
        controller.onSortSelected(LibrarySort.NAME)
        assertEquals(listOf(3L, 2L), controller.playlistAround(2L).map { it.id })
        assertEquals(listOf(1L, 4L), controller.playlistAround(1L).map { it.id })
        assertTrue(controller.playlistAround(99L).isEmpty())
        assertTrue(controller.playlistAround(null).isEmpty())
    }

    @Test
    fun `refresh keeps the list on screen while reading again`() = runTest {
        val [controller, _] = newController()
        controller.refresh()
        assertTrue(controller.loaded)
        assertEquals(4, controller.allVideos.size)
    }

    @Test
    fun `the header is big while it is in view`() = runTest {
        val [controller, _] = newController()
        controller.onListScrolled(0)
        assertFalse(controller.compactHeader)
    }

    @Test
    fun `the header is compact once it has scrolled away`() = runTest {
        val [controller, _] = newController()
        controller.onListScrolled(1)
        assertTrue(controller.compactHeader)
        controller.onListScrolled(7)
        assertTrue(controller.compactHeader)
    }

    @Test
    fun `scrolling back to the header makes it big again`() = runTest {
        val [controller, _] = newController()
        controller.onListScrolled(3)
        controller.onListScrolled(0)
        assertFalse(controller.compactHeader)
    }
}
