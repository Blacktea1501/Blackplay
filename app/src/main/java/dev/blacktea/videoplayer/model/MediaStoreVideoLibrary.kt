package dev.blacktea.videoplayer.model

import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import android.util.*
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.*

private const val THUMBNAIL_WIDTH_PX = 480
private const val THUMBNAIL_HEIGHT_PX = THUMBNAIL_WIDTH_PX * 9 / 16
private const val THUMBNAIL_CACHE_BYTES = 24 * 1024 * 1024

/** At most this many thumbnails are made at once, so scrolling a long list does not swamp the device. */
private const val THUMBNAIL_WORKERS = 3

/** The real [VideoLibrary]: lists videos from Android's MediaStore and takes thumbnails from it. */
class MediaStoreVideoLibrary(context: Context) : VideoLibrary {
    private val resolver = context.applicationContext.contentResolver
    private val workers = Semaphore(THUMBNAIL_WORKERS)
    private val cache = object : LruCache<Long, Bitmap>(THUMBNAIL_CACHE_BYTES) {
        override fun sizeOf(key: Long, value: Bitmap) = value.byteCount
    }

    override suspend fun loadVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        // The folder path column exists from Android 10.
        val hasPath = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        val columns = buildList {
            add(MediaStore.Video.Media._ID)
            add(MediaStore.Video.Media.DISPLAY_NAME)
            add(MediaStore.Video.Media.DURATION)
            add(MediaStore.Video.Media.SIZE)
            add(MediaStore.Video.Media.DATE_ADDED)
            add(MediaStore.Video.Media.WIDTH)
            add(MediaStore.Video.Media.HEIGHT)
            add(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
            if (hasPath) add(MediaStore.MediaColumns.RELATIVE_PATH)
        }.toTypedArray()
        val videos = mutableListOf<VideoItem>()
        try {
            resolver.query(videoCollectionUri(), columns, null, null, null)?.use { cursor ->
                val id = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val name = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val duration = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val size = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val added = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val width = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val height = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val folder = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val path = if (hasPath) cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH) else -1
                while (cursor.moveToNext()) {
                    videos += VideoItem(
                        id = cursor.getLong(id),
                        title = (cursor.getString(name) ?: "").substringBeforeLast('.'),
                        durationMs = cursor.getLong(duration),
                        sizeBytes = cursor.getLong(size),
                        addedSeconds = cursor.getLong(added),
                        width = cursor.getInt(width),
                        height = cursor.getInt(height),
                        folder = cursor.getString(folder) ?: "",
                        relativePath = if (path >= 0) cursor.getString(path) ?: "" else "",
                    )
                }
            }
        } catch (e: SecurityException) {
            // The permission was taken away while the app runs: show an empty library.
        }
        videos
    }

    override val canManage: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R

    override fun trashRequest(videos: List<VideoItem>): IntentSender? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && videos.isNotEmpty()) {
            MediaStore.createTrashRequest(resolver, videos.map { it.uri }, true).intentSender
        } else {
            null
        }

    override fun writeRequest(videos: List<VideoItem>): IntentSender? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && videos.isNotEmpty()) {
            MediaStore.createWriteRequest(resolver, videos.map { it.uri }).intentSender
        } else {
            null
        }

    override suspend fun move(videos: List<VideoItem>, relativePath: String): Int = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext 0
        val values = ContentValues().apply { put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath) }
        videos.count { video ->
            try {
                resolver.update(video.uri, values, null, null) > 0
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Android refuses folders that videos may not live in, and files it may not change.
                false
            }
        }
    }

    override suspend fun thumbnailFor(video: VideoItem): Bitmap? {
        cache.get(video.id)?.let { return it }
        return withContext(Dispatchers.IO) {
            workers.withPermit {
                val bitmap = try {
                    makeThumbnail(video)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
                bitmap?.also { cache.put(video.id, it) }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun makeThumbnail(video: VideoItem): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.loadThumbnail(video.uri, Size(THUMBNAIL_WIDTH_PX, THUMBNAIL_HEIGHT_PX), null)
        } else {
            MediaStore.Video.Thumbnails.getThumbnail(resolver, video.id, MediaStore.Video.Thumbnails.MINI_KIND, null)
        }
}
