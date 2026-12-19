package dev.blacktea.videoplayer.model

/** One audio or subtitle track of the open video that the user can pick. */
data class TrackOption(
    /** Names the track to the model. Only valid for the video that is open now. */
    val id: String,
    /** A language code such as "en", or null when the file does not say. */
    val language: String?,
    /** The name the file gives the track, or null. */
    val label: String?,
    /** The number of audio channels, or null for subtitles and when unknown. */
    val channelCount: Int?,
    val selected: Boolean,
)
