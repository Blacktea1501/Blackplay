package dev.blacktea.videoplayer.util

import androidx.media3.common.MimeTypes
import dev.blacktea.videoplayer.model.TrackOption
import org.junit.Assert.*
import org.junit.Test
import java.util.Locale

class TrackFormatTest {
    private fun track(language: String? = null, label: String? = null, channels: Int? = null) =
        TrackOption(id = "0:0", language = language, label = label, channelCount = channels, selected = false)

    @Test
    fun `a track names its language in the user's language`() {
        assertEquals("English", trackTitle(track(language = "en"), Locale.ENGLISH))
        assertEquals("Deutsch", trackTitle(track(language = "de"), Locale.GERMAN))
    }

    @Test
    fun `surround layouts follow the language`() {
        assertEquals("English · 5.1", trackTitle(track(language = "en", channels = 6), Locale.ENGLISH))
    }

    @Test
    fun `the file's own label is kept when it adds something`() {
        assertEquals("English · Commentary", trackTitle(track(language = "en", label = "Commentary"), Locale.ENGLISH))
        assertEquals("Forced", trackTitle(track(label = "Forced"), Locale.ENGLISH))
    }

    @Test
    fun `a label that only repeats the language is dropped`() {
        assertEquals("English", trackTitle(track(language = "en", label = "english"), Locale.ENGLISH))
    }

    @Test
    fun `an unknown language and no label give no title`() {
        assertNull(trackTitle(track(), Locale.ENGLISH))
        assertNull(trackTitle(track(language = "und"), Locale.ENGLISH))
        assertNull(trackTitle(track(label = "  "), Locale.ENGLISH))
    }

    @Test
    fun `subtitle files are told apart by their extension`() {
        assertEquals(MimeTypes.APPLICATION_SUBRIP, subtitleMimeType("Movie.de.srt"))
        assertEquals(MimeTypes.TEXT_VTT, subtitleMimeType("movie.VTT"))
        assertEquals(MimeTypes.TEXT_SSA, subtitleMimeType("movie.ass"))
        assertEquals(MimeTypes.TEXT_SSA, subtitleMimeType("movie.ssa"))
        assertEquals(MimeTypes.APPLICATION_TTML, subtitleMimeType("movie.ttml"))
    }

    @Test
    fun `other files are not subtitle files`() {
        assertNull(subtitleMimeType("movie.mkv"))
        assertNull(subtitleMimeType("srt"))
        assertNull(subtitleMimeType(""))
    }
}
