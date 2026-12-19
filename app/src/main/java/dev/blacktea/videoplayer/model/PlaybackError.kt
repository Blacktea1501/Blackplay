package dev.blacktea.videoplayer.model

/** Why the open video cannot play. */
enum class PlaybackError {
    /** The file could not be read: it is gone, or the app may no longer open it. */
    UNREADABLE,

    /** The file is damaged, or its format or codec is one this device cannot play. */
    UNSUPPORTED,

    /** Any other failure. */
    OTHER,
}
