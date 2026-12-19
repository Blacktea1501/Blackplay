package dev.blacktea.videoplayer.util

import androidx.annotation.OptIn
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import dev.blacktea.videoplayer.model.TrackOption
import java.util.Locale

/**
 * A readable name for a track, such as "English · 5.1", or null when the file says nothing about it.
 * The view then shows a numbered name in the user's language.
 */
fun trackTitle(track: TrackOption, locale: Locale = Locale.getDefault()): String? {
    val language = track.language
        ?.takeUnless { it.equals("und", ignoreCase = true) }
        ?.let { Locale.forLanguageTag(it).getDisplayLanguage(locale) }
        ?.takeIf { it.isNotBlank() }
        ?.replaceFirstChar { it.titlecase(locale) }
    val label = track.label?.takeIf { it.isNotBlank() && !it.equals(language, ignoreCase = true) }
    val channels = track.channelCount?.let(::formatChannels)
    return listOfNotNull(language, label, channels).joinToString(" · ").ifEmpty { null }
}

/** The subtitle format a file name stands for, as a MIME type, or null when it is not a subtitle file the player reads. */
@OptIn(UnstableApi::class)
fun subtitleMimeType(fileName: String): String? = when (fileName.substringAfterLast('.', "").lowercase()) {
    "srt" -> MimeTypes.APPLICATION_SUBRIP
    "vtt" -> MimeTypes.TEXT_VTT
    "ass", "ssa" -> MimeTypes.TEXT_SSA
    "ttml", "dfxp", "xml" -> MimeTypes.APPLICATION_TTML
    else -> null
}
