package dev.blacktea.videoplayer.controller

import dev.blacktea.videoplayer.model.TrackOption
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

class TrackChoicesTest {
    private val model = FakePlayerModel()

    private fun TestScope.newController() = PlayerController(model, backgroundScope, clock = { 0L })

    private fun track(id: String, language: String? = null, selected: Boolean = false) =
        TrackOption(id = id, language = language, label = null, channelCount = null, selected = selected)

    @Test
    fun `the menu opens and closes with its button`() = runTest {
        val controller = newController()
        controller.tracks.onButtonClicked()
        assertTrue(controller.tracks.menuVisible)
        controller.tracks.onButtonClicked()
        assertFalse(controller.tracks.menuVisible)
    }

    @Test
    fun `a single audio track is no choice`() = runTest {
        model.audioTracks = listOf(track("0:0", "en", selected = true))
        val controller = newController()
        assertTrue(controller.tracks.audioChoices.isEmpty())
    }

    @Test
    fun `several audio tracks are listed`() = runTest {
        model.audioTracks = listOf(track("0:0", "en", selected = true), track("1:0", "de"))
        val controller = newController()
        assertEquals(listOf("0:0", "1:0"), controller.tracks.audioChoices.map { it.id })
    }

    @Test
    fun `picking an audio track plays it and closes the menu`() = runTest {
        val controller = newController()
        controller.tracks.onButtonClicked()
        controller.tracks.onAudioSelected("1:0")
        assertEquals(listOf("1:0"), model.selectedAudioIds)
        assertFalse(controller.tracks.menuVisible)
    }

    @Test
    fun `picking a subtitle track shows it, and off hides subtitles`() = runTest {
        val controller = newController()
        controller.tracks.onSubtitleSelected("2:0")
        controller.tracks.onSubtitleSelected(null)
        assertEquals(listOf("2:0", null), model.selectedSubtitleIds)
    }

    @Test
    fun `subtitles are off while no subtitle track is selected`() = runTest {
        val controller = newController()
        model.subtitleTracks = listOf(track("2:0", "en"))
        assertTrue(controller.tracks.subtitlesOff)
        model.subtitleTracks = listOf(track("2:0", "en", selected = true))
        assertFalse(controller.tracks.subtitlesOff)
    }

    @Test
    fun `loading a file pauses the video and asks for the picker`() = runTest {
        val controller = newController()
        controller.tracks.onButtonClicked()
        controller.tracks.onLoadFileClicked()
        assertTrue(controller.tracks.pickerRequested)
        assertFalse(controller.tracks.menuVisible)
        assertFalse(model.isPlaying)
        controller.tracks.onPickerLaunched()
        assertFalse(controller.tracks.pickerRequested)
    }

    @Test
    fun `backing out of the picker resumes a video that was playing`() = runTest {
        val controller = newController()
        controller.tracks.onLoadFileClicked()
        controller.tracks.onFilePicked(null)
        assertTrue(model.isPlaying)
        assertTrue(model.addedSubtitleFiles.isEmpty())
        assertFalse(controller.tracks.fileRejected)
    }

    @Test
    fun `backing out of the picker leaves a paused video paused`() = runTest {
        model.isPlaying = false
        val controller = newController()
        controller.tracks.onLoadFileClicked()
        controller.tracks.onFilePicked(null)
        assertFalse(model.isPlaying)
        assertEquals(0, model.playPauseToggles)
    }

    @Test
    fun `an open menu keeps the controls from hiding`() = runTest {
        val controller = newController()
        controller.tracks.onButtonClicked()
        testScheduler.advanceTimeBy(60_000)
        assertTrue(controller.controlsVisible)
    }

    @Test
    fun `going back closes the menu`() = runTest {
        val controller = newController()
        controller.tracks.onButtonClicked()
        controller.onBackPressed()
        assertFalse(controller.tracks.menuVisible)
    }
}
