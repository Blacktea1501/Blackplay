package dev.blacktea.videoplayer.model

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

/**
 * Puts the 3 second test clip (assets/clip.mkv, 192x108) into the device's MediaStore and reads it back
 * through the real [MediaStoreVideoLibrary]. The app owns the file it inserts, so no storage permission is needed.
 * The file is removed again after each test.
 */
@RunWith(AndroidJUnit4::class)
class MediaStoreVideoLibraryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val resolver = context.contentResolver
    private val library = MediaStoreVideoLibrary(context)

    @Before
    fun setUp() {
        removeTestVideos() // Leftovers of an earlier run that crashed.
    }

    @After
    fun tearDown() {
        removeTestVideos()
    }

    @Test
    fun listsAVideoWithItsDetails() {
        val id = insertClip()
        val video = loadTestVideo(id)
        assertEquals("blackplay-test-clip", video.title)
        assertEquals(192, video.width)
        assertEquals(108, video.height)
        assertEquals(3000f, video.durationMs.toFloat(), 200f)
        assertTrue(video.sizeBytes > 0)
        assertEquals(TEST_FOLDER, video.folder)
        assertEquals("Movies/$TEST_FOLDER/", video.relativePath)
        assertTrue(video.addedSeconds > 0)
    }

    @Test
    fun theVideoLinkIsTheOneTheModelRecognizes() {
        val video = loadTestVideo(insertClip())
        assertEquals(video.id, mediaStoreIdOf(video.uri))
    }

    @Test
    fun makesAThumbnailAndKeepsIt() = runBlocking {
        val video = loadTestVideo(insertClip())
        val first = library.thumbnailFor(video)
        assertNotNull(first)
        assertTrue(first!!.width > 0 && first.height > 0)
        // The second call comes from the cache.
        assertSame(first, library.thumbnailFor(video))
    }

    @Test
    fun noThumbnailForAVideoThatIsGone() = runBlocking {
        val video = loadTestVideo(insertClip())
        removeTestVideos()
        assertNull(library.thumbnailFor(video))
    }

    @Test
    fun movesAVideoToAnotherFolder() = runBlocking {
        val video = loadTestVideo(insertClip())
        assertEquals(1, library.move(listOf(video), "Movies/$TEST_FOLDER-moved/"))
        val moved = loadTestVideo(video.id)
        assertEquals("Movies/$TEST_FOLDER-moved/", moved.relativePath)
        assertEquals("$TEST_FOLDER-moved", moved.folder)
    }

    @Test
    fun aFolderAndroidRefusesMovesNothing() = runBlocking {
        val video = loadTestVideo(insertClip())
        // Videos may not live in the Documents folder.
        assertEquals(0, library.move(listOf(video), "Documents/$TEST_FOLDER/"))
        assertEquals("Movies/$TEST_FOLDER/", loadTestVideo(video.id).relativePath)
    }

    @Test
    fun dialogsAreOfferedOnlyForARealList() {
        assertTrue(library.canManage)
        val video = loadTestVideo(insertClip())
        assertNotNull(library.trashRequest(listOf(video)))
        assertNotNull(library.writeRequest(listOf(video)))
        assertNull(library.trashRequest(emptyList()))
        assertNull(library.writeRequest(emptyList()))
    }

    private fun loadTestVideo(id: Long): VideoItem =
        runBlocking { library.loadVideos() }.firstOrNull { it.id == id } ?: throw AssertionError("The inserted video $id was not listed")

    /** Adds the test clip to MediaStore, the way a camera or a download would, and returns its id. */
    private fun insertClip(): Long {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "blackplay-test-clip.mkv")
            put(MediaStore.Video.Media.MIME_TYPE, "video/x-matroska")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/$TEST_FOLDER/")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri: Uri = resolver.insert(videoCollectionUri(), values) ?: error("MediaStore refused the insert")
        resolver.openOutputStream(uri)!!.use { output ->
            InstrumentationRegistry.getInstrumentation().context.assets.open("clip.mkv").use { it.copyTo(output) }
        }
        // Clearing the pending flag makes Android read the video's duration and size.
        resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        return uri.lastPathSegment!!.toLong()
    }

    private fun removeTestVideos() {
        resolver.delete(
            videoCollectionUri(),
            "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
            arrayOf("Movies/$TEST_FOLDER%"),
        )
        // MediaStore deletes the files but leaves their empty folders behind.
        val movies = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
        movies.listFiles { file -> file.isDirectory && file.name.startsWith(TEST_FOLDER) }?.forEach { it.delete() }
    }

    private companion object {
        const val TEST_FOLDER = "BlackplayTest"
    }
}
