package dev.blacktea.videoplayer.controller

import android.graphics.Bitmap
import dev.blacktea.videoplayer.model.VideoItem
import dev.blacktea.videoplayer.model.VideoLibrary

/** A [VideoLibrary] that returns a list the test sets. */
class FakeVideoLibrary(var videos: List<VideoItem> = emptyList()) : VideoLibrary {
    var loads = 0

    override suspend fun loadVideos(): List<VideoItem> {
        loads++
        return videos
    }

    override suspend fun thumbnailFor(video: VideoItem): Bitmap? = null
}
