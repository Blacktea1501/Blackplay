package dev.blacktea.videoplayer.model

import android.content.Context
import android.graphics.SurfaceTexture
import android.net.Uri
import android.view.Surface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File

/**
 * Plays a real 3 second clip through the real [ExoPlayerModel] on the device.
 *
 * The clip (assets/clip.mkv) is 192x108 at 25 fps with two audio tracks (English "First audio",
 * German "Second audio") and one embedded subtitle track. assets/loaded.srt is a separate subtitle file.
 */
@RunWith(AndroidJUnit4::class)
class ExoPlayerModelTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = ApplicationProvider.getApplicationContext()
    private lateinit var model: ExoPlayerModel
    private lateinit var clip: Uri
    private lateinit var subtitleFile: Uri

    @Before
    fun setUp() {
        // Settings live in SharedPreferences, so start from the defaults.
        context.getSharedPreferences("player_settings", Context.MODE_PRIVATE).edit().clear().commit()
        clip = copyAsset("clip.mkv")
        subtitleFile = copyAsset("loaded.srt")
        // The player must be created on the main thread.
        onMain { model = ExoPlayerModel(context) }
    }

    @After
    fun tearDown() {
        onMain { model.release() }
    }

    @Test
    fun startsWithoutAVideo() {
        assertFalse(model.hasVideo)
        assertNull(model.videoUri)
        assertFalse(model.isPlaying)
        assertTrue(model.audioTracks.isEmpty())
        assertTrue(model.subtitleTracks.isEmpty())
    }

    @Test
    fun openingAVideoStartsPlayingIt() {
        onMain { model.open(clip) }
        assertTrue(model.hasVideo)
        assertEquals(clip, model.videoUri)
        waitUntil("the video plays") { model.isPlaying }
    }

    @Test
    fun aVideoCountsAsPlayingWhileItBuffers() {
        var playingAtOnce = false
        onMain {
            model.open(clip)
            playingAtOnce = model.isPlaying
        }
        assertTrue("playing before the first frame", playingAtOnce)
    }

    @Test
    fun pausingRightAfterOpeningKeepsTheVideoPaused() {
        onMain {
            model.open(clip)
            model.pause()
        }
        waitUntil("the duration is known") { model.refreshProgress(); model.durationMs > 0 }
        Thread.sleep(500)
        assertFalse(model.isPlaying)
        onMain { model.refreshProgress() }
        assertTrue("stayed at the start, was ${model.positionMs}", model.positionMs < 100)
    }

    @Test
    fun aFileThatIsNotAVideoReportsThatItCannotPlay() {
        onMain { model.open(subtitleFile) }
        waitUntil("the error is known") { model.playbackError != null }
        assertEquals(PlaybackError.UNSUPPORTED, model.playbackError)
        assertFalse(model.isPlaying)
    }

    @Test
    fun aMissingFileReportsThatItCannotBeRead() {
        onMain { model.open(Uri.fromFile(File(context.cacheDir, "missing.mp4"))) }
        waitUntil("the error is known") { model.playbackError != null }
        assertEquals(PlaybackError.UNREADABLE, model.playbackError)
    }

    @Test
    fun aVideoThatFailedOpensAgainAndTheNextVideoClearsTheError() {
        val missing = File(context.cacheDir, "late.mkv").also { it.delete() }
        val late = Uri.fromFile(missing)
        onMain { model.open(late) }
        waitUntil("the error is known") { model.playbackError != null }
        // The file appears, and opening the same video again tries again instead of keeping the failure.
        clip.path?.let { File(it).copyTo(missing, overwrite = true) }
        onMain { model.open(late) }
        assertNull(model.playbackError)
        waitUntil("the video plays") { model.refreshProgress(); model.durationMs > 0 && model.isPlaying }
        onMain { model.open(subtitleFile) }
        waitUntil("the next error is known") { model.playbackError != null }
        onMain { model.open(clip) }
        assertNull(model.playbackError)
        missing.delete()
    }

    @Test
    fun knowsTheDurationAndTheShapeOfThePicture() {
        // The player only reports a picture size once it has a surface to draw on, as the app's video view gives it.
        onMain {
            model.videoPlayer.setVideoSurface(Surface(SurfaceTexture(0)))
            model.open(clip)
        }
        waitUntil("the duration is known") { model.refreshProgress(); model.durationMs > 0 }
        assertEquals(3000f, model.durationMs.toFloat(), 200f)
        waitUntil("the picture size is known") { model.videoAspectRatio != null }
        var ratio = 0f
        onMain { ratio = model.videoAspectRatio!! }
        assertEquals(192f / 108f, ratio, 0.01f)
    }

    @Test
    fun playPauseTogglesPlayback() {
        onMain { model.open(clip) }
        waitUntil("the video plays") { model.isPlaying }
        onMain { model.togglePlayPause() }
        waitUntil("the video pauses") { !model.isPlaying }
        onMain { model.togglePlayPause() }
        waitUntil("the video plays again") { model.isPlaying }
    }

    @Test
    fun seekingMovesThePosition() {
        openPaused()
        onMain { model.seekTo(1500) }
        waitUntil("the position is at the target") { model.refreshProgress(); model.positionMs in 1450..1550 }
    }

    @Test
    fun skippingStaysInsideTheVideo() {
        openPaused()
        onMain { model.skipBy(-10_000) }
        assertEquals(0L, model.positionMs)
        onMain { model.skipBy(100_000) }
        waitUntil("the position is at the end") { model.refreshProgress(); model.positionMs >= model.durationMs - 50 }
    }

    @Test
    fun playingAFinishedVideoStartsItAgainFromTheBeginning() {
        openPaused()
        onMain { model.seekTo(model.durationMs - 100); model.togglePlayPause() }
        waitUntil("the video ends") { model.hasEnded }
        onMain { model.togglePlayPause() }
        waitUntil("the video plays again") { !model.hasEnded && model.isPlaying }
        onMain { model.refreshProgress() }
        assertTrue("restarted near the start, was ${model.positionMs}", model.positionMs < model.durationMs - 500)
    }

    @Test
    fun loopingRepeatsTheVideoInsteadOfEnding() {
        openPaused()
        onMain { model.toggleLoop() }
        waitUntil("loop is on") { model.isLooping }
        onMain { model.seekTo(model.durationMs - 100); model.togglePlayPause() }
        // Past the end the video would be finished. Looping keeps it playing from the start.
        Thread.sleep(800)
        assertFalse(model.hasEnded)
        assertTrue(model.isPlaying)
        onMain { model.toggleLoop() }
        waitUntil("loop is off") { !model.isLooping }
    }

    @Test
    fun thePlaybackSpeedChanges() {
        onMain { model.open(clip) }
        onMain { model.changePlaybackSpeed(1.5f) }
        waitUntil("the speed is 1.5") { model.playbackSpeed == 1.5f }
    }

    @Test
    fun steppingForwardShowsTheNextFrameAndPauses() {
        openPaused()
        onMain { model.seekTo(1000) }
        waitUntil("the position is at the target") { model.refreshProgress(); model.positionMs in 950..1050 }
        onMain { model.stepFrame(forward = true) }
        waitUntil("the step moved on a frame") { model.refreshProgress(); model.positionMs in 1020..1200 }
        waitUntil("the video paused again") { !model.isPlaying }
    }

    @Test
    fun steppingBackMovesThePositionBackByAFrame() {
        openPaused()
        onMain { model.seekTo(1000) }
        waitUntil("the position is at the target") { model.refreshProgress(); model.positionMs in 950..1050 }
        onMain { model.stepFrame(forward = false) }
        waitUntil("the step moved back a frame") { model.refreshProgress(); model.positionMs in 900..990 }
    }

    @Test
    fun listsTheAudioAndSubtitleTracksOfTheVideo() {
        onMain { model.open(clip) }
        waitUntil("the tracks are listed") { model.audioTracks.size == 2 && model.subtitleTracks.size == 1 }
        assertEquals(listOf("First audio", "Second audio"), model.audioTracks.map { it.label })
        assertEquals(listOf("en", "de"), model.audioTracks.map { it.language })
        assertEquals("Embedded subtitle", model.subtitleTracks.single().label)
        assertEquals(1, model.audioTracks.count { it.selected })
    }

    @Test
    fun selectingAnAudioTrackMakesItThePlayingOne() {
        onMain { model.open(clip) }
        waitUntil("the tracks are listed") { model.audioTracks.size == 2 }
        val second = model.audioTracks[1]
        onMain { model.selectAudioTrack(second.id) }
        waitUntil("the second track is selected") { model.audioTracks.firstOrNull { it.id == second.id }?.selected == true }
        assertEquals(1, model.audioTracks.count { it.selected })
    }

    @Test
    fun aSubtitleTrackCanBeShownAndSwitchedOff() {
        onMain { model.open(clip) }
        waitUntil("the subtitle is listed") { model.subtitleTracks.size == 1 }
        onMain { model.selectSubtitleTrack(model.subtitleTracks.single().id) }
        waitUntil("the subtitle is shown") { !model.subtitlesOff }
        onMain { model.selectSubtitleTrack(null) }
        waitUntil("the subtitles are off") { model.subtitlesOff }
    }

    @Test
    fun anUnknownTrackIdChangesNothing() {
        onMain { model.open(clip) }
        waitUntil("the tracks are listed") { model.audioTracks.size == 2 }
        val before = model.audioTracks
        onMain {
            model.selectAudioTrack("nonsense")
            model.selectAudioTrack("9:9")
            model.selectAudioTrack("0:0") // Group 0 is the video, not audio.
        }
        Thread.sleep(300)
        assertEquals(before, model.audioTracks)
    }

    @Test
    fun aLoadedSubtitleFileIsListedAndShownRightAway() {
        onMain { model.open(clip) }
        waitUntil("the tracks are listed") { model.subtitleTracks.size == 1 }
        var added = false
        onMain { added = model.addSubtitleFile(subtitleFile) }
        assertTrue(added)
        waitUntil("the file is listed and shown") {
            model.subtitleTracks.size == 2 && model.subtitleTracks.any { it.label == "loaded.srt" && it.selected }
        }
        assertEquals(2, model.audioTracks.size)
    }

    @Test
    fun aFileThatIsNotASubtitleFormatIsRefused() {
        onMain { model.open(clip) }
        waitUntil("the tracks are listed") { model.subtitleTracks.size == 1 }
        var added = true
        onMain { added = model.addSubtitleFile(clip) }
        assertFalse(added)
        assertEquals(1, model.subtitleTracks.size)
    }

    @Test
    fun aSubtitleFileNeedsAnOpenVideo() {
        var added = true
        onMain { added = model.addSubtitleFile(subtitleFile) }
        assertFalse(added)
    }

    @Test
    fun reportsTheDetailsOfTheVideo() {
        onMain { model.open(clip) }
        waitUntil("the video and audio details are known") { model.refreshVideoInfo(); model.videoInfo?.audioMimeType != null }
        val info = model.videoInfo!!
        assertEquals(192, info.width)
        assertEquals(108, info.height)
        assertEquals("video/avc", info.videoMimeType)
        assertEquals(DynamicRange.SDR, info.dynamicRange)
        assertEquals("audio/mp4a-latm", info.audioMimeType)
    }

    @Test
    fun closingTheVideoClearsEverything() {
        onMain { model.open(clip) }
        waitUntil("the tracks are listed") { model.audioTracks.size == 2 }
        onMain { model.close() }
        assertFalse(model.hasVideo)
        assertNull(model.videoInfo)
        assertEquals(0L, model.positionMs)
        assertEquals(0L, model.durationMs)
        waitUntil("playback stops") { !model.isPlaying }
    }

    @Test
    fun openingTheVideoThatIsAlreadyOpenDoesNotRestartIt() {
        openPaused()
        onMain { model.seekTo(1500) }
        waitUntil("the position is at the target") { model.refreshProgress(); model.positionMs in 1450..1550 }
        onMain { model.open(clip) }
        onMain { model.refreshProgress() }
        assertTrue("stayed at 1.5 s, was ${model.positionMs}", model.positionMs in 1450..1550)
    }

    @Test
    fun settingsChangesAreKept() {
        onMain {
            model.changeSkipSeconds(30)
            model.changeAutoHideSeconds(12)
            model.changeAutoHideControls(false)
            model.changeFadeControls(false)
            model.markStoragePermissionAsked()
        }
        assertEquals(30, model.skipSeconds)
        assertEquals(12, model.autoHideSeconds)
        assertFalse(model.autoHideControls)
        assertFalse(model.fadeControls)
        assertTrue(model.storagePermissionAsked)
    }

    /** Opens the clip, waits until it is ready, and pauses it so positions stay put. */
    private fun openPaused() {
        onMain { model.open(clip) }
        waitUntil("the video is ready") { model.refreshProgress(); model.durationMs > 0 && model.isPlaying }
        onMain { model.togglePlayPause() }
        waitUntil("the video pauses") { !model.isPlaying }
    }

    private fun copyAsset(name: String): Uri {
        val target = File(context.cacheDir, name)
        instrumentation.context.assets.open(name).use { input -> target.outputStream().use { input.copyTo(it) } }
        return Uri.fromFile(target)
    }

    /** Runs [block] on the main thread and waits for it, because the player only works there. */
    private fun onMain(block: () -> Unit) = instrumentation.runOnMainSync(block)

    /** Checks [condition] on the main thread until it holds, or fails after a timeout. */
    private fun waitUntil(what: String, timeoutMs: Long = 10_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (true) {
            var holds = false
            onMain { holds = condition() }
            if (holds) return
            if (System.currentTimeMillis() > deadline) fail("Timed out waiting until $what")
            Thread.sleep(50)
        }
    }
}
