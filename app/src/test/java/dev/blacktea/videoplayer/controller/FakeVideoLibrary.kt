package dev.blacktea.videoplayer.controller

import android.content.IntentSender
import android.graphics.Bitmap
import dev.blacktea.videoplayer.model.*

/** A [VideoLibrary] that returns a list the test sets. */
class FakeVideoLibrary(var videos: List<VideoItem> = emptyList()) : VideoLibrary {
    var loads = 0

    override suspend fun loadVideos(): List<VideoItem> {
        loads++
        return videos
    }

    override suspend fun thumbnailFor(video: VideoItem): Bitmap? = null

    override var canManage = true
    val trashRequests = mutableListOf<List<Long>>()
    val writeRequests = mutableListOf<List<Long>>()
    val moves = mutableListOf<Pair<List<Long>, String>>()

    /** How many videos [move] reports as moved; null means all of them. */
    var movedCount: Int? = null

    // A real request is an Android dialog, which a unit test cannot make, so the fake only records the ask.
    override fun trashRequest(videos: List<VideoItem>): IntentSender? {
        trashRequests += videos.map { it.id }
        return null
    }

    override fun writeRequest(videos: List<VideoItem>): IntentSender? {
        writeRequests += videos.map { it.id }
        return null
    }

    override suspend fun move(videos: List<VideoItem>, relativePath: String): Int {
        moves += videos.map { it.id } to relativePath
        return movedCount ?: videos.size
    }
}
